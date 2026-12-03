package com.chuange.diy.backend.service;

import com.chuange.diy.backend.model.db.DesignSnapshot;
import com.chuange.diy.backend.model.db.DiyDesign;
import com.chuange.diy.backend.model.db.Product;
import com.chuange.diy.backend.model.db.ShopUser;
import com.chuange.diy.backend.model.db.UserDesign;
import com.chuange.diy.backend.model.dto.DesignItemDto;
import com.chuange.diy.backend.model.dto.DesignRequest;
import com.chuange.diy.backend.model.dto.DesignResponse;
import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;
import com.chuange.diy.backend.repository.DesignSnapshotRepository;
import com.chuange.diy.backend.repository.DiyDesignRepository;
import com.chuange.diy.backend.repository.ProductRepository;
import com.chuange.diy.backend.repository.ShopUserRepository;
import com.chuange.diy.backend.repository.UserDesignRepository;
import com.chuange.diy.backend.service.validator.DesignValidator;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import static com.chuange.diy.backend.model.exception.AppError.ERROR1301;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1402;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1405;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1406;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1407;
import static com.chuange.diy.backend.model.exception.AppError.ERROR310;

@Service
public class DesignService {

    private static final Logger logger = LoggerFactory.getLogger(DesignService.class);

    private final DiyDesignRepository designRepository;
    private final DesignSnapshotRepository snapshotRepository;
    private final UserDesignRepository userDesignRepository;
    private final ShopUserRepository userRepository;
    private final ProductRepository productRepository;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate requiresNewTx;

    private final BigDecimal minWristCm;
    private final BigDecimal maxWristCm;
    private final int maxItemsPerDesign;
    private final int maxSavedDesignsPerUser;

    public DesignService(DiyDesignRepository designRepository,
                         DesignSnapshotRepository snapshotRepository,
                         UserDesignRepository userDesignRepository,
                         ShopUserRepository userRepository,
                         ProductRepository productRepository,
                         ObjectMapper objectMapper,
                         PlatformTransactionManager transactionManager,
                         @Value("${app.diy.min-wrist-cm:8.0}") BigDecimal minWristCm,
                         @Value("${app.diy.max-wrist-cm:25.0}") BigDecimal maxWristCm,
                         @Value("${app.diy.max-items-per-design:60}") int maxItemsPerDesign,
                         @Value("${app.diy.max-saved-designs-per-user:20}") int maxSavedDesignsPerUser) {
        this.designRepository = designRepository;
        this.snapshotRepository = snapshotRepository;
        this.userDesignRepository = userDesignRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.objectMapper = objectMapper;
        this.requiresNewTx = new TransactionTemplate(transactionManager);
        this.requiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.minWristCm = minWristCm;
        this.maxWristCm = maxWristCm;
        this.maxItemsPerDesign = maxItemsPerDesign;
        this.maxSavedDesignsPerUser = maxSavedDesignsPerUser;
    }

    public int getMaxSavedDesignsPerUser() {
        return maxSavedDesignsPerUser;
    }

    @Transactional
    public DesignResponse saveUserDesign(ShopUser principal, DesignRequest request) {
        if (principal == null) {
            throw new ServiceExceptionResponse(ERROR310, 401);
        }
        ShopUser user = userRepository.findById(principal.id)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR310, 401));

        DesignValidator.validateSave(request, minWristCm, maxWristCm, maxItemsPerDesign);

        long savedCount = userDesignRepository.countByUser_IdAndDeletedAtIsNull(user.id);
        if (savedCount >= maxSavedDesignsPerUser) {
            throw new ServiceExceptionResponse(
                    ERROR1406,
                    400,
                    "Maximum saved designs limit (" + maxSavedDesignsPerUser + ") reached"
            );
        }

        BigDecimal wristCm = request.wristCm == null ? new BigDecimal("16.00") : request.wristCm;
        List<CanonicalItem> canonicalItems = new ArrayList<>(request.items.size());
        Map<Long, Product> productMap = loadProductsByIds(request.items);

        double totalLengthMm = 0.0;
        for (DesignItemDto item : request.items) {
            Product product = productMap.get(item.productId);
            if (product == null) {
                throw new ServiceExceptionResponse(ERROR1301, 400, "Product id=" + item.productId + " not found");
            }
            totalLengthMm += computeProductLengthMm(product);
            canonicalItems.add(new CanonicalItem(product.id, Boolean.TRUE.equals(item.flipped)));
        }

        double maxAllowedLengthMm = (wristCm.doubleValue() + 1.0) * 10.0;
        if (totalLengthMm > maxAllowedLengthMm + 0.01) {
            throw new ServiceExceptionResponse(
                    ERROR1405,
                    400,
                    String.format(Locale.ROOT, "Total length %.1fmm exceeds max %.1fmm", totalLengthMm, maxAllowedLengthMm)
            );
        }

        String canonicalJson = writeJson(canonicalItems);
        String contentHash = sha256Hex(canonicalJson);

        DesignSnapshot snapshot = findOrCreateSnapshot(contentHash, canonicalJson, request.imageUrl);

        UserDesign userDesign = new UserDesign();
        userDesign.user = user;
        userDesign.snapshot = snapshot;
        userDesign.title = (request.title == null || request.title.isBlank()) ? "我的手串方案" : request.title.trim();
        userDesign.wristCm = wristCm;
        userDesign.isPublic = false;

        UserDesign saved = userDesignRepository.save(userDesign);
        logger.info("Saved UserDesign id={} for userId={}, shareCode={}", saved.id, user.id, snapshot.shareCode);
        return toUserDesignResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<DesignResponse> listMine(ShopUser principal) {
        if (principal == null) {
            throw new ServiceExceptionResponse(ERROR310, 401);
        }
        List<UserDesign> list = userDesignRepository.findByUser_IdAndDeletedAtIsNullOrderByIdDesc(principal.id);
        List<DesignResponse> result = new ArrayList<>(list.size());
        for (UserDesign ud : list) {
            result.add(toUserDesignResponse(ud));
        }
        return result;
    }

    @Transactional
    public void deleteMine(ShopUser principal, Long designId) {
        if (principal == null) {
            throw new ServiceExceptionResponse(ERROR310, 401);
        }
        UserDesign ud = userDesignRepository.findByIdAndUser_IdAndDeletedAtIsNull(designId, principal.id)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1407, 404));
        ud.deletedAt = LocalDateTime.now();
        userDesignRepository.save(ud);
        logger.info("Soft-deleted UserDesign id={} for userId={}", designId, principal.id);
    }

    @Transactional(readOnly = true)
    public DesignResponse getByShareCode(String shareCode) {
        if (shareCode == null || shareCode.isBlank()) {
            throw new ServiceExceptionResponse(ERROR1407, 404);
        }
        DesignSnapshot snapshot = snapshotRepository.findByShareCode(shareCode.trim())
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1407, 404));
        return toSnapshotResponse(snapshot);
    }

    @Transactional(readOnly = true)
    public List<DesignResponse> listAllForAdmin() {
        List<DiyDesign> all = new ArrayList<>(designRepository.findAll());
        all.sort(Comparator.comparing((DiyDesign d) -> d.id).reversed());

        List<DesignResponse> result = new ArrayList<>();
        for (DiyDesign d : all) {
            result.add(toLegacyResponse(d));
        }
        return result;
    }

    public String writeJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            throw new ServiceExceptionResponse(ERROR1402, 400);
        }
    }

    public Object readJson(String json) {
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(json, Object.class);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private DesignSnapshot findOrCreateSnapshot(String contentHash, String canonicalJson, String imageUrl) {
        DesignSnapshot existing = snapshotRepository.findByContentHash(contentHash).orElse(null);
        if (existing != null) {
            if ((existing.imageUrl == null || existing.imageUrl.isBlank())
                    && imageUrl != null && !imageUrl.isBlank()) {
                existing.imageUrl = imageUrl;
                return snapshotRepository.save(existing);
            }
            logger.info("Reusing existing DesignSnapshot shareCode={}", existing.shareCode);
            return existing;
        }

        for (int len = 16; len <= 32; len += 2) {
            String candidateCode = contentHash.substring(0, len);
            try {
                DesignSnapshot created = requiresNewTx.execute(status -> {
                    DesignSnapshot snap = new DesignSnapshot();
                    snap.contentHash = contentHash;
                    snap.shareCode = candidateCode;
                    snap.itemsJson = canonicalJson;
                    snap.imageUrl = imageUrl;
                    return snapshotRepository.saveAndFlush(snap);
                });
                if (created != null) {
                    logger.info("Created new DesignSnapshot id={}, shareCode={}", created.id, created.shareCode);
                    return created;
                }
            } catch (DataIntegrityViolationException ex) {
                DesignSnapshot concurrent = snapshotRepository.findByContentHash(contentHash).orElse(null);
                if (concurrent != null) {
                    logger.info("Reusing concurrently created DesignSnapshot shareCode={}", concurrent.shareCode);
                    return concurrent;
                }
                logger.warn("ShareCode prefix collision for length={}, retrying with longer prefix", len);
            }
        }
        throw new ServiceExceptionResponse(ERROR1402, 500, "Failed to allocate unique shareCode");
    }

    private Map<Long, Product> loadProductsByIds(List<DesignItemDto> items) {
        List<Long> ids = items.stream()
                .map(i -> i.productId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, Product> map = new HashMap<>();
        for (Product p : productRepository.findAllById(ids)) {
            map.put(p.id, p);
        }
        return map;
    }

    private double computeProductLengthMm(Product p) {
        String type = (p.diyType == null || p.diyType.isBlank()) ? "BEAD" : p.diyType.trim().toUpperCase(Locale.ROOT);
        BigDecimal len;
        if ("BEAD".equals(type) || "PENDANT".equals(type)) {
            len = p.diameterMm != null ? p.diameterMm : p.widthMm;
        } else {
            len = p.widthMm != null ? p.widthMm : p.diameterMm;
        }
        return len == null ? 0.0 : Math.max(0.0, len.doubleValue());
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new ServiceExceptionResponse(ERROR1402, 500, "SHA-256 unavailable");
        }
    }

    private HydratedItems hydrateSnapshotItems(String itemsJson) {
        List<CanonicalItem> canonical = new ArrayList<>();
        if (itemsJson != null && !itemsJson.isBlank()) {
            try {
                canonical = objectMapper.readValue(itemsJson, new TypeReference<>() {});
            } catch (Exception ignored) {
                canonical = new ArrayList<>();
            }
        }

        List<Long> ids = canonical.stream().map(CanonicalItem::productId).distinct().toList();
        Map<Long, Product> productMap = new HashMap<>();
        for (Product p : productRepository.findAllById(ids)) {
            productMap.put(p.id, p);
        }

        BigDecimal totalPrice = BigDecimal.ZERO;
        List<Map<String, Object>> hydrated = new ArrayList<>(canonical.size());
        for (CanonicalItem ci : canonical) {
            Product p = productMap.get(ci.productId());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("productId", ci.productId());
            item.put("flipped", ci.flipped());
            if (p != null) {
                item.put("id", p.id);
                item.put("name", p.name);
                item.put("imageUrl", p.imageUrl);
                item.put("diameterMm", p.diameterMm);
                item.put("diyType", p.diyType);
                item.put("widthMm", p.widthMm);
                item.put("heightMm", p.heightMm);
                item.put("price", p.price);
                item.put("weight", p.weight);
                item.put("elementType", p.elementType);
                item.put("enabled", p.enabled);
                item.put("stock", p.stock);
                if (p.price != null) {
                    totalPrice = totalPrice.add(p.price);
                }
            } else {
                item.put("available", false);
            }
            hydrated.add(item);
        }
        return new HydratedItems(hydrated, totalPrice);
    }

    private DesignResponse toUserDesignResponse(UserDesign ud) {
        DesignSnapshot snap = ud.snapshot;
        HydratedItems hydrated = hydrateSnapshotItems(snap.itemsJson);

        DesignResponse res = new DesignResponse();
        res.id = ud.id;
        res.shareCode = snap.shareCode;
        res.userId = ud.user != null ? ud.user.id : null;
        res.userName = ud.user != null ? ud.user.name : "";
        res.phone = (ud.user != null && ud.user.phone != null) ? ud.user.phone.getFormatted() : "";
        res.title = ud.title;
        res.wristCm = ud.wristCm;
        res.totalPrice = hydrated.totalPrice();
        res.imageUrl = snap.imageUrl;
        res.isPublic = ud.isPublic;
        res.items = hydrated.items();
        res.createdAt = ud.createdAt;
        return res;
    }

    private DesignResponse toSnapshotResponse(DesignSnapshot snap) {
        HydratedItems hydrated = hydrateSnapshotItems(snap.itemsJson);

        DesignResponse res = new DesignResponse();
        res.id = snap.id;
        res.shareCode = snap.shareCode;
        res.title = "";
        res.totalPrice = hydrated.totalPrice();
        res.imageUrl = snap.imageUrl;
        res.items = hydrated.items();
        res.createdAt = snap.createdAt;
        return res;
    }

    private DesignResponse toLegacyResponse(DiyDesign d) {
        DesignResponse res = new DesignResponse();
        res.id = d.id;
        res.userId = d.user != null ? d.user.id : null;
        res.userName = d.user != null ? d.user.name : "";
        res.phone = (d.user != null && d.user.phone != null) ? d.user.phone.getFormatted() : "";
        res.title = d.title;
        res.wristCm = d.wristCm;
        res.totalPrice = d.totalPrice;
        res.imageUrl = d.imageUrl;
        res.items = readJson(d.designJson);
        res.createdAt = d.createdAt;
        return res;
    }

    private record CanonicalItem(Long productId, boolean flipped) {}

    private record HydratedItems(List<Map<String, Object>> items, BigDecimal totalPrice) {}
}
