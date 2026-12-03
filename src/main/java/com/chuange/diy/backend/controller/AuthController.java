package com.chuange.diy.backend.controller;

import com.chuange.diy.backend.lib.LogHelper;
import com.chuange.diy.backend.model.db.ShopUser;
import com.chuange.diy.backend.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    public record RegisterRequest(String username, String email, String password,
                                  String name, String phoneCountryCode, String phone) {}

    public record LoginRequest(String account, String password) {}

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody RegisterRequest req) {
        Map<String, Object> maskedReq = new LinkedHashMap<>();
        maskedReq.put("username", req.username());
        maskedReq.put("email", req.email());
        maskedReq.put("password", req.password() != null ? "masked" : null);
        maskedReq.put("name", req.name());
        maskedReq.put("phoneCountryCode", req.phoneCountryCode());
        maskedReq.put("phone", req.phone());
        LogHelper.logRequest(logger, maskedReq, "register user");

        Map<String, Object> res = authService.register(
                req.username(), req.email(), req.password(),
                req.name(), req.phoneCountryCode(), req.phone()
        );
        LogHelper.logResponse(logger, Map.of("userId", res.get("userId"), "username", res.get("username")));
        return res;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody LoginRequest req) {
        Map<String, Object> maskedReq = new LinkedHashMap<>();
        maskedReq.put("account", req.account());
        maskedReq.put("password", req.password() != null ? "masked" : null);
        LogHelper.logRequest(logger, maskedReq, "login user");

        Map<String, Object> res = authService.login(req.account(), req.password());
        LogHelper.logResponse(logger, Map.of("userId", res.get("userId"), "username", res.get("username")));
        return res;
    }

    @GetMapping("/me")
    public Map<String, Object> me(Authentication authentication) {
        LogHelper.logRequest(logger, "get current user profile");
        ShopUser user = (authentication != null && authentication.getPrincipal() instanceof ShopUser u) ? u : null;
        Map<String, Object> res = authService.getProfile(user);
        LogHelper.logResponse(logger);
        return res;
    }
}