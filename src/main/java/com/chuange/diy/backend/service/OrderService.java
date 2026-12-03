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
import com.chuange.diy.backend.service.validator.OrderValidator;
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

@Service
public class OrderService {

    private final ShopOrderRepository orderRepository;
    private final ShopOrderItemRepository orderItemRepository;
    private final ShopUserRepository userRepository;
    private final ProductRepository productRepository;
    private final DiyDesignRepository designRepository;
    private final DesignService designService;

    public OrderService(ShopOrderRepository orderRepository,
                        ShopOrderItemRepository orderItemRepository,
                        ShopUserRepository userRepository,
                        ProductRepository productRepository,
                        DiyDesignRepository designRepository,
                        DesignService designService) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.designRepository = designRepository;
        this.designService = designService;
    }

    @Transactional
    public OrderResponse createOrder(OrderRequest request) {
        Map<Long, Integer> grouped = OrderValidator.validateAndGroupItems(request);

        ShopUser user = resolveCustomer(request);

        ShopOrder order = new ShopOrder();
        order.user = user;
        order.address = request.address.trim();
        order.orderNo = generateUniqueOrderNo();
        order.totalPrice = BigDecimal.ZERO;
        order.status = "PENDING";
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
        order = orderRepository.save(order);
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long id) {
        ShopOrder order = orderRepository.findById(id)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1501, 404));
        return toResponse(order);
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
    public OrderResponse payOrder(Long id) {
        ShopOrder order = orderRepository.findById(id)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1501, 404));
        if ("PAID".equals(order.status)) {
            throw new ServiceExceptionResponse(ERROR1502, 400);
        }
        if (!"PENDING".equals(order.status)) {
            throw new ServiceExceptionResponse(ERROR1503, 400);
        }

        List<ShopOrderItem> lines = orderItemRepository.findByOrder_Id(id);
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
        order.paymentMethod = "SIMULATED";
        order.paidAt = LocalDateTime.now();
        order = orderRepository.save(order);
        return toResponse(order);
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

    private ShopUser resolveCustomer(OrderRequest request) {
        if (request.userId != null) {
            ShopUser existing = userRepository.findById(request.userId)
                    .orElseThrow(() -> new ServiceExceptionResponse(ERROR1002, 404, "User not found"));
            existing.name = request.name.trim();
            existing.phone = new PhoneNumber("CN", "86", request.phone.trim()).normalized();
            return userRepository.save(existing);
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

    private OrderResponse toResponse(ShopOrder order) {
        OrderResponse res = new OrderResponse();
        res.id = order.id;
        res.orderNo = order.orderNo;
        res.userId = order.user != null ? order.user.id : null;
        res.name = order.user != null ? order.user.name : "";
        res.phone = (order.user != null && order.user.phone != null) ? order.user.phone.getFormatted() : "";
        res.address = order.address;
        res.totalPrice = order.totalPrice;
        res.status = order.status;
        res.paymentMethod = order.paymentMethod;
        res.paidAt = order.paidAt;
        res.createdAt = order.createdAt;
        res.designImageUrl = order.design == null ? null : order.design.imageUrl;

        List<ShopOrderItem> lines = orderItemRepository.findByOrder_Id(order.id);
        List<OrderItemResponse> itemList = new ArrayList<>();
        for (ShopOrderItem x : lines) {
            OrderItemResponse itemRes = new OrderItemResponse();
            itemRes.productId = x.productId;
            itemRes.productName = x.productName;
            itemRes.quantity = x.quantity;
            itemRes.unitPrice = x.unitPrice;
            itemRes.diameterMm = x.diameterMm == null ? BigDecimal.ZERO : x.diameterMm;
            itemList.add(itemRes);
        }
        res.items = itemList;
        return res;
    }
}