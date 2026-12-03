package com.chuange.diy.backend.service;

import com.chuange.diy.backend.model.db.AddressType;
import com.chuange.diy.backend.model.db.ShopUser;
import com.chuange.diy.backend.model.db.UserAddress;
import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;
import com.chuange.diy.backend.repository.ShopUserRepository;
import com.chuange.diy.backend.repository.UserAddressRepository;
import com.chuange.diy.backend.service.validator.UserValidator;
import com.chuange.diy.backend.tool.JwtTool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.chuange.diy.backend.model.exception.AppError.ERROR102;
import static com.chuange.diy.backend.model.exception.AppError.ERROR103;
import static com.chuange.diy.backend.model.exception.AppError.ERROR105;
import static com.chuange.diy.backend.model.exception.AppError.ERROR310;

@Service
public class AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    private final ShopUserRepository shopUserRepository;
    private final UserAddressRepository userAddressRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTool jwtTool;

    public AuthService(ShopUserRepository shopUserRepository,
                       UserAddressRepository userAddressRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTool jwtTool) {
        this.shopUserRepository = shopUserRepository;
        this.userAddressRepository = userAddressRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTool = jwtTool;
    }

    @Transactional
    public Map<String, Object> register(String username, String email, String password,
                                        String name, String phoneCountryCode, String phone) {
        UserValidator.validateRegister(username, email, password, name, phoneCountryCode, phone);

        String cleanUsername = username.trim();
        if (shopUserRepository.existsByUsername(cleanUsername)) {
            logger.warn("Register rejected: username already exists: {}", cleanUsername);
            throw new ServiceExceptionResponse(ERROR105, 409);
        }
        String cleanEmail = email.trim();
        if (shopUserRepository.existsByEmail(cleanEmail)) {
            logger.warn("Register rejected: email already exists: {}", cleanEmail);
            throw new ServiceExceptionResponse(ERROR102, 409);
        }

        String cleanPhone = (phone == null || phone.isBlank()) ? "" : phone.trim();
        String cleanCountryCode = cleanPhone.isEmpty()
                ? null
                : ((phoneCountryCode == null || phoneCountryCode.isBlank()) ? "+86" : phoneCountryCode.trim());

        ShopUser user = new ShopUser();
        user.username = cleanUsername;
        user.email = cleanEmail;
        user.passwordHash = passwordEncoder.encode(password);
        user.role = "USER";
        user.name = (name == null || name.isBlank()) ? cleanUsername : name.trim();
        user.phoneCountryCode = cleanCountryCode;
        user.phone = cleanPhone;

        ShopUser saved = shopUserRepository.save(user);
        logger.info("Registered new user id={}, username={}", saved.id, saved.username);
        return buildAuthPayload(saved);
    }

    public Map<String, Object> login(String account, String password) {
        UserValidator.validateLogin(account, password);

        String cleanAccount = account.trim();
        ShopUser user = shopUserRepository.findByUsername(cleanAccount)
                .or(() -> shopUserRepository.findByEmail(cleanAccount))
                .orElseThrow(() -> {
                    logger.warn("Login failed: account not found: {}", cleanAccount);
                    return new ServiceExceptionResponse(ERROR103, 401);
                });

        if (user.passwordHash == null || !passwordEncoder.matches(password, user.passwordHash)) {
            logger.warn("Login failed: invalid password for user id={}", user.id);
            throw new ServiceExceptionResponse(ERROR103, 401);
        }

        logger.info("User login succeeded id={}, username={}", user.id, user.username);
        return buildAuthPayload(user);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getProfile(ShopUser principal) {
        if (principal == null) {
            throw new ServiceExceptionResponse(ERROR310, 401);
        }
        ShopUser user = shopUserRepository.findById(principal.id)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR310, 401));
        List<UserAddress> allAddresses = userAddressRepository.findByUser_IdOrderByIsDefaultDescIdAsc(user.id);
        List<UserAddress> shippingAddresses = allAddresses.stream()
                .filter(a -> a.type == AddressType.SHIPPING)
                .toList();
        List<UserAddress> billingAddresses = allAddresses.stream()
                .filter(a -> a.type == AddressType.BILLING)
                .toList();

        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("userId", user.id);
        profile.put("username", user.username == null ? "" : user.username);
        profile.put("email", user.email == null ? "" : user.email);
        profile.put("name", user.name == null ? "" : user.name);
        profile.put("phoneCountryCode", user.phoneCountryCode == null ? "" : user.phoneCountryCode);
        profile.put("phone", user.phone == null ? "" : user.phone);
        profile.put("address", user.address == null ? "" : user.address);
        profile.put("shippingAddresses", shippingAddresses);
        profile.put("billingAddresses", billingAddresses);
        profile.put("role", user.role);
        return profile;
    }

    private Map<String, Object> buildAuthPayload(ShopUser user) {
        String token = jwtTool.generateToken(user);
        return Map.of(
                "token", token,
                "userId", user.id,
                "username", user.username == null ? "" : user.username,
                "name", user.name == null ? "" : user.name,
                "role", user.role
        );
    }
}