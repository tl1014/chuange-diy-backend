package com.chuange.diy.backend.controller;

import com.chuange.diy.backend.lib.LogHelper;
import com.chuange.diy.backend.model.dto.DesignRequest;
import com.chuange.diy.backend.model.dto.DesignResponse;
import com.chuange.diy.backend.service.DesignService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DesignController {

    private static final Logger logger = LoggerFactory.getLogger(DesignController.class);
    private final DesignService designService;

    public DesignController(DesignService designService) {
        this.designService = designService;
    }

    @PostMapping("/designs")
    public DesignResponse save(@RequestBody DesignRequest request) {
        LogHelper.logRequest(logger, request, "save design");
        DesignResponse res = designService.saveDesign(request);
        LogHelper.logResponse(logger, Map.of("designId", res.id, "totalPrice", res.totalPrice));
        return res;
    }

    @GetMapping("/designs/user/{userId}")
    public List<DesignResponse> byUser(@PathVariable Long userId) {
        LogHelper.logRequest(logger, "list designs for userId=" + userId);
        List<DesignResponse> res = designService.listByUserId(userId);
        LogHelper.logResponse(logger, Map.of("count", res.size()));
        return res;
    }

    @GetMapping("/admin/designs")
    public List<DesignResponse> allForAdmin() {
        LogHelper.logRequest(logger, "list all designs for admin");
        List<DesignResponse> res = designService.listAllForAdmin();
        LogHelper.logResponse(logger, Map.of("count", res.size()));
        return res;
    }
}