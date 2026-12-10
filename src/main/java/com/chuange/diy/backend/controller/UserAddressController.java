package com.chuange.diy.backend.controller;

import com.chuange.diy.backend.lib.LogHelper;
import com.chuange.diy.backend.model.db.AddressType;
import com.chuange.diy.backend.model.db.ShopUser;
import com.chuange.diy.backend.model.db.UserAddress;
import com.chuange.diy.backend.model.db.embeddable.Address;
import com.chuange.diy.backend.model.db.embeddable.PhoneNumber;
import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;
import com.chuange.diy.backend.service.UserAddressService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

import static com.chuange.diy.backend.model.exception.AppError.ERROR101;
import static com.chuange.diy.backend.model.exception.AppError.ERROR310;

@RestController
@RequestMapping("/api/addresses")
public class UserAddressController {

    private static final Logger logger = LoggerFactory.getLogger(UserAddressController.class);
    private final UserAddressService userAddressService;

    public UserAddressController(UserAddressService userAddressService) {
        this.userAddressService = userAddressService;
    }

    public record AddressUpsertRequest(AddressType type,
                                       String recipientName,
                                       PhoneNumber phone,
                                       Address address,
                                       Boolean isDefault,
                                       Boolean alsoAddToOtherType) {}

    @GetMapping
    public List<UserAddress> list(@RequestParam(required = false) AddressType type,
                                  Authentication authentication) {
        ShopUser user = requireUser(authentication);
        LogHelper.logRequest(logger, Map.of("userId", user.id, "type", type != null ? type.name() : "ALL"), "list user addresses");
        List<UserAddress> list = userAddressService.listByUser(user.id, type);
        LogHelper.logResponse(logger, Map.of("count", list.size()));
        return list;
    }

    @PostMapping
    public UserAddress create(@RequestBody AddressUpsertRequest req,
                              Authentication authentication) {
        ShopUser user = requireUser(authentication);
        if (req == null) {
            throw new ServiceExceptionResponse(ERROR101, 400, "Address payload is required");
        }
        LogHelper.logRequest(logger, req, "create user address");
        UserAddress saved = userAddressService.create(
                user.id,
                req.type(),
                req.recipientName(),
                req.phone(),
                req.address(),
                Boolean.TRUE.equals(req.isDefault()),
                Boolean.TRUE.equals(req.alsoAddToOtherType())
        );
        LogHelper.logResponse(logger, Map.of("id", saved.id, "type", saved.type, "isDefault", saved.isDefault));
        return saved;
    }

    @PutMapping("/{id}")
    public UserAddress update(@PathVariable Long id,
                              @RequestBody AddressUpsertRequest req,
                              Authentication authentication) {
        ShopUser user = requireUser(authentication);
        if (req == null) {
            throw new ServiceExceptionResponse(ERROR101, 400, "Address payload is required");
        }
        LogHelper.logRequest(logger, req, "update user address id=" + id);
        UserAddress saved = userAddressService.update(
                user.id,
                id,
                req.type(),
                req.recipientName(),
                req.phone(),
                req.address(),
                req.isDefault()
        );
        LogHelper.logResponse(logger, Map.of("id", saved.id, "type", saved.type, "isDefault", saved.isDefault));
        return saved;
    }

    @PutMapping("/{id}/default")
    public UserAddress setDefault(@PathVariable Long id, Authentication authentication) {
        ShopUser user = requireUser(authentication);
        LogHelper.logRequest(logger, Map.of("userId", user.id, "addressId", id), "set default user address");
        UserAddress saved = userAddressService.setDefault(user.id, id);
        LogHelper.logResponse(logger, Map.of("id", saved.id, "type", saved.type, "isDefault", saved.isDefault));
        return saved;
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable Long id, Authentication authentication) {
        ShopUser user = requireUser(authentication);
        LogHelper.logRequest(logger, Map.of("userId", user.id, "addressId", id), "delete user address");
        userAddressService.delete(user.id, id);
        LogHelper.logResponse(logger, Map.of("deleted", true));
        return Map.of("deleted", true);
    }

    private ShopUser requireUser(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof ShopUser u) {
            return u;
        }
        throw new ServiceExceptionResponse(ERROR310, 401);
    }
}
