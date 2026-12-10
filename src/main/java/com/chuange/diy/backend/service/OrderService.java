package com.chuange.diy.backend.service;

import com.chuange.diy.backend.model.db.DiyDesign;
import com.chuange.diy.backend.model.db.Product;
import com.chuange.diy.backend.model.db.ShopOrder;
import com.chuange.diy.backend.model.db.ShopOrderItem;
import com.chuange.diy.backend.model.db.ShopUser;
import com.chuange.diy.backend.model.db.embeddable.PhoneNumber;
import com.chuange.diy.backend.model.dto.OrderItemResponse;
import com.chuange.diy.backend.model.dto.OrderRequest;
import com.chuange.diy.backend.model.dto.OrderResponse;
import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;
import com.chuange.diy.backend.repository.DiyDesignRepository;
import com.chuange.diy.backend.repository.ProductRepository;
import com.chuange.diy.backend.repository.ShopOrderItemRepository;
import com.chuange.diy.backend.repository.ShopOrderRepository;
import com.chuange.diy.backend.repository.ShopUserRepository;
import com.chuange.diy.backend.payment.PaymentProperties;
import com.chuange.diy.backend.service.validator.OrderValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static com.chuange.diy.backend.model.exception.AppError.ERROR1002;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1301;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1302;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1303;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1501;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1502;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1503;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1504;
import static com.chuange.diy.backend.model.exception.AppError.ERROR310;
import static com.chuange.diy.backend.model.exception.AppError.ERROR403;

@Service
public class OrderService {

    private static final Logger logger = LoggerFactory.getLogger(OrderService.class);

    private final ShopOrderRepository orderRepository;
    private final ShopOrderItemRepository orderItemRepository;
    private final ShopUserRepository userRepository;
    private final ProductRepository productRepository;
    private final DiyDesignRepository designRepository;
    private final DesignService designService;
    private final PaymentProperties paymentProperties;

    public OrderService(ShopOrderRepository orderRepository,
                        ShopOrderItemRepository orderItemRepository,
                        ShopUserRepository userRepository,
                        ProductRepository productRepository,
                        DiyDesignRepository designRepository,
                        DesignService designService,
                        PaymentProperties paymentProperties) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.designRepository = designRepository;
        this.designService = designService;
        this.paymentProperties = paymentProperties;
    }

    @Transactional
    public OrderResponse createOrder(OrderRequest request, ShopUser principal) {
        Map<Long, Integer> grouped = OrderValidator.validateAndGroupItems(request);

        ShopUser user = resolveCustomer(request, principal);

        ShopOrder order = new ShopOrder();
        order.user = user;
        order.recipientName = request.name.trim();
        order.recipientPhone = (request.phoneDetail != null && !request.phoneDetail.isEmpty())
                ? request.phoneDetail.normalized().getFormatted()
                : request.phone.trim();
        order.address = (request.shippingAddress != null)
                ? request.shippingAddress.getFullAddress()
                : request.address.trim();
        order.orderNo = generateUniqueOrderNo();
        order.totalPrice = BigDecimal.ZERO;
        order.currency = paymentProperties.getCurrency();
        order.status = "PENDING";
        order.paymentMethod = "HOSTED_CHECKOUT";
        order.paymentProvider = paymentProperties.getProvider();
        if (request.designId != null) {
            order.design = designRepository.findById(request.designId).orElse(null);
        }
        order = orderRepository.save(order);

        BigDecimal total = BigDecimal.ZERO;
        List<ShopOrderItem> orderItems = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : grouped.entrySet()) {
            Product product = productRepository.findById(entry.getKey())
                    .orElseThrow(() -> new ServiceExceptionResponse(ERROR1301, 400));
            if (!Boolean.TRUE.equals(product.enabled)) {
                throw new ServiceExceptionResponse(ERROR1302, 400, product.name);
            }
            if (product.stock == null || product.stock < entry.getValue()) {
                throw new ServiceExceptionResponse(ERROR1303, 409, product.name);
            }

            ShopOrderItem item = new ShopOrderItem();
            item.order = order;
            item.productId = product.id;
            item.productName = product.name;
            item.quantity = entry.getValue();
            item.unitPrice = product.price;
            item.diameterMm = product.diameterMm;
            orderItems.add(item);

            total = total.add(product.price.multiply(BigDecimal.valueOf(entry.getValue())));
        }
        orderItemRepository.saveAll(orderItems);

        order.totalPrice = total;

        boolean hasDiyDesign = (request.designItems != null && !request.designItems.isEmpty())
                || (request.designImageUrl != null && !request.designImageUrl.isBlank());
        if (hasDiyDesign) {
            DiyDesign snapshotDesign = new DiyDesign();
            snapshotDesign.user = user;
            snapshotDesign.title = "订单DIY方案 " + order.orderNo;
            snapshotDesign.wristCm = request.wristCm == null ? new BigDecimal("16") : request.wristCm;
            snapshotDesign.totalPrice = total;
            snapshotDesign.imageUrl = request.designImageUrl;
            Object rawDesignItems = (request.designItems == null || request.designItems.isEmpty())
                    ? request.items
                    : request.designItems;
            snapshotDesign.designJson = designService.writeJson(rawDesignItems);
            snapshotDesign = designRepository.save(snapshotDesign);
            order.design = snapshotDesign;
        }
        order = orderRepository.save(order);
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long id, ShopUser principal) {
        ShopOrder order = getAuthorizedOrderEntity(id, principal);
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public ShopOrder getAuthorizedOrderEntity(Long id, ShopUser principal) {
        if (principal == null) {
            throw new ServiceExceptionResponse(ERROR310, 401);
        }
        ShopOrder order = orderRepository.findById(id)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1501, 404));
        boolean isAdmin = "ADMIN".equalsIgnoreCase(principal.role);
        if (!isAdmin && (order.user == null || !order.user.id.equals(principal.id))) {
            throw new ServiceExceptionResponse(ERROR403, 403);
        }
        return order;
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> listMine(ShopUser principal) {
        if (principal == null) {
            throw new ServiceExceptionResponse(ERROR310, 401);
        }
        List<ShopOrder> orders = orderRepository.findByUser_IdOrderByIdDesc(principal.id);
        List<OrderResponse> result = new ArrayList<>(orders.size());
        for (ShopOrder order : orders) {
            result.add(toResponse(order));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> listAllForAdmin() {
        List<ShopOrder> all = new ArrayList<>(orderRepository.findAll());
        all.sort(Comparator.comparing((ShopOrder o) -> o.id).reversed());

        List<OrderResponse> result = new ArrayList<>();
        for (ShopOrder order : all) {
            result.add(toResponse(order));
        }
        return result;
    }

    @Transactional
    public OrderResponse payOrder(Long id, ShopUser principal) {
        ShopOrder order = getAuthorizedOrderEntity(id, principal);
        if ("PAID".equals(order.status)) {
            throw new ServiceExceptionResponse(ERROR1502, 400);
        }
        if (!"PENDING".equals(order.status)) {
            throw new ServiceExceptionResponse(ERROR1503, 400);
        }
        ShopOrder paid = markOrderPaid(order, "MOCK", "SIMULATED", "MOCK-" + order.orderNo);
        return toResponse(paid);
    }

    @Transactional
    public ShopOrder markOrderPaid(ShopOrder order,
                                   String provider,
                                   String paymentMethod,
                                   String providerTransactionId) {
        if ("PAID".equals(order.status)) {
            return order;
        }
        if (!"PENDING".equals(order.status)) {
            throw new ServiceExceptionResponse(ERROR1503, 400);
        }

        List<ShopOrderItem> lines = orderItemRepository.findByOrder_Id(order.id);
        for (ShopOrderItem line : lines) {
            Product product = productRepository.findById(line.productId)
                    .orElseThrow(() -> new ServiceExceptionResponse(ERROR1301, 400, line.productName));
            int currentStock = product.stock == null ? 0 : product.stock;
            if (currentStock < line.quantity) {
                throw new ServiceExceptionResponse(ERROR1303, 409, line.productName);
            }
            product.stock = currentStock - line.quantity;
            productRepository.save(product);
        }

        order.status = "PAID";
        if (provider != null && !provider.isBlank()) {
            order.paymentProvider = provider;
        }
        if (paymentMethod != null && !paymentMethod.isBlank()) {
            order.paymentMethod = paymentMethod;
        }
        if (providerTransactionId != null && !providerTransactionId.isBlank()) {
            order.providerTransactionId = providerTransactionId;
        }
        order.paidAt = LocalDateTime.now();
        ShopOrder saved = orderRepository.save(order);
        logger.info("Marked order id={}, orderNo={} as PAID via provider={}", saved.id, saved.orderNo, saved.paymentProvider);
        return saved;
    }

    @Transactional
    public OrderResponse cancelOrder(Long id) {
        ShopOrder order = orderRepository.findById(id)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1501, 404));
        if ("PAID".equals(order.status)) {
            throw new ServiceExceptionResponse(ERROR1504, 400);
        }
        order.status = "CANCELLED";
        order = orderRepository.save(order);
        return toResponse(order);
    }

    private ShopUser resolveCustomer(OrderRequest request, ShopUser principal) {
        if (principal != null) {
            return userRepository.findById(principal.id)
                    .orElseThrow(() -> new ServiceExceptionResponse(ERROR310, 401));
        }
        if (request.userId != null) {
            return userRepository.findById(request.userId)
                    .orElseThrow(() -> new ServiceExceptionResponse(ERROR1002, 404, "User not found"));
        }
        ShopUser customer = new ShopUser();
        customer.name = request.name.trim();
        customer.phone = new PhoneNumber("CN", "86", request.phone.trim()).normalized();
        return userRepository.save(customer);
    }

    private String generateUniqueOrderNo() {
        String orderNo;
        do {
            orderNo = "CG" + System.currentTimeMillis()
                    + UUID.randomUUID().toString().substring(0, 4).toUpperCase(Locale.ROOT);
        } while (orderRepository.existsByOrderNo(orderNo));
        return orderNo;
    }

    public OrderResponse toResponse(ShopOrder order) {
        OrderResponse res = new OrderResponse();
        res.id = order.id;
        res.orderNo = order.orderNo;
        res.userId = order.user != null ? order.user.id : null;
        res.name = (order.recipientName != null && !order.recipientName.isBlank())
                ? order.recipientName
                : (order.user != null ? order.user.name : "");
        res.phone = (order.recipientPhone != null && !order.recipientPhone.isBlank())
                ? order.recipientPhone
                : ((order.user != null && order.user.phone != null) ? order.user.phone.getFormatted() : "");
        res.address = order.address;
        res.totalPrice = order.totalPrice;
        res.currency = order.currency;
        res.status = order.status;
        res.paymentMethod = order.paymentMethod;
        res.paymentProvider = order.paymentProvider;
        res.providerTransactionId = order.providerTransactionId;
        res.checkoutUrl = order.checkoutUrl;
        res.paidAt = order.paidAt;
        res.createdAt = order.createdAt;
        res.wristCm = order.design == null ? null : order.design.wristCm;
        res.designImageUrl = order.design == null ? null : order.design.imageUrl;

        List<ShopOrderItem> lines = orderItemRepository.findByOrder_Id(order.id);
        List<Long> productIds = lines.stream()
                .map(x -> x.productId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, Product> productMap = new java.util.HashMap<>();
        if (!productIds.isEmpty()) {
            for (Product p : productRepository.findAllById(productIds)) {
                productMap.put(p.id, p);
            }
        }

        List<OrderItemResponse> itemList = new ArrayList<>();
        for (ShopOrderItem x : lines) {
            OrderItemResponse itemRes = new OrderItemResponse();
            itemRes.productId = x.productId;
            itemRes.productName = x.productName;
            itemRes.quantity = x.quantity;
            itemRes.unitPrice = x.unitPrice;
            itemRes.diameterMm = x.diameterMm == null ? BigDecimal.ZERO : x.diameterMm;
            Product prod = productMap.get(x.productId);
            itemRes.imageUrl = prod != null ? prod.imageUrl : null;
            itemList.add(itemRes);
        }
        res.items = itemList;
        return res;
    }
}