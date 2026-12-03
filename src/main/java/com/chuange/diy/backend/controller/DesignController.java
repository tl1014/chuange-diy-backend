package com.chuange.diy.backend.controller;

import com.chuange.diy.backend.lib.LogHelper;
import com.chuange.diy.backend.model.db.ShopUser;
import com.chuange.diy.backend.model.dto.DesignRequest;
import com.chuange.diy.backend.model.dto.DesignResponse;
import com.chuange.diy.backend.service.DesignService;
import com.chuange.diy.backend.service.MediaStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DesignController {

    private static final Logger logger = LoggerFactory.getLogger(DesignController.class);
    private final DesignService designService;
    private final MediaStorageService mediaStorageService;

    public DesignController(DesignService designService, MediaStorageService mediaStorageService) {
        this.designService = designService;
        this.mediaStorageService = mediaStorageService;
    }

    @PostMapping("/designs/image")
    public Map<String, String> uploadDesignImage(@RequestParam("file") MultipartFile file) {
        LogHelper.logRequest(logger, "upload user design image (size=" + (file == null ? 0 : file.getSize()) + ")");
        String url = mediaStorageService.storeImage(file, "designs");
        Map<String, String> res = Map.of("url", url);
        LogHelper.logResponse(logger, res);
        return res;
    }

    @PostMapping("/designs")
    public DesignResponse save(Authentication authentication, @RequestBody DesignRequest request) {
        LogHelper.logRequest(logger, "save user design (items=" + (request == null || request.items == null ? 0 : request.items.size()) + ")");
        ShopUser user = extractUser(authentication);
        DesignResponse res = designService.saveUserDesign(user, request);
        LogHelper.logResponse(logger, Map.of("designId", res.id, "shareCode", res.shareCode));
        return res;
    }

    @GetMapping("/designs/mine")
    public Map<String, Object> mine(Authentication authentication) {
        LogHelper.logRequest(logger, "list current user designs");
        ShopUser user = extractUser(authentication);
        List<DesignResponse> items = designService.listMine(user);
        Map<String, Object> res = Map.of(
                "items", items,
                "count", items.size(),
                "maxSaved", designService.getMaxSavedDesignsPerUser()
        );
        LogHelper.logResponse(logger, Map.of("count", items.size()));
        return res;
    }

    @DeleteMapping("/designs/{id}")
    public void deleteMine(Authentication authentication, @PathVariable Long id) {
        LogHelper.logRequest(logger, "delete user design id=" + id);
        ShopUser user = extractUser(authentication);
        designService.deleteMine(user, id);
        LogHelper.logResponse(logger);
    }

    @GetMapping("/designs/share/{shareCode}")
    public DesignResponse byShareCode(@PathVariable String shareCode) {
        LogHelper.logRequest(logger, "get shared design shareCode=" + shareCode);
        DesignResponse res = designService.getByShareCode(shareCode);
        LogHelper.logResponse(logger, Map.of("shareCode", res.shareCode));
        return res;
    }

    @GetMapping("/admin/designs")
    public List<DesignResponse> allForAdmin() {
        LogHelper.logRequest(logger, "list all designs for admin");
        List<DesignResponse> res = designService.listAllForAdmin();
        LogHelper.logResponse(logger, Map.of("count", res.size()));
        return res;
    }

    private ShopUser extractUser(Authentication authentication) {
        return (authentication != null && authentication.getPrincipal() instanceof ShopUser u) ? u : null;
    }
}
