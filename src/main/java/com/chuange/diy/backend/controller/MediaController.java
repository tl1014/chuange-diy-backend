package com.chuange.diy.backend.controller;

import com.chuange.diy.backend.lib.LogHelper;
import com.chuange.diy.backend.service.MediaStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/media")
public class MediaController {

    private static final Logger logger = LoggerFactory.getLogger(MediaController.class);
    private final MediaStorageService mediaStorageService;

    public MediaController(MediaStorageService mediaStorageService) {
        this.mediaStorageService = mediaStorageService;
    }

    @PostMapping("/image")
    public Map<String, String> uploadImage(@RequestParam("file") MultipartFile file,
                                           @RequestParam(value = "folder", required = false) String folder) {
        LogHelper.logRequest(logger, "upload media image (folder=" + folder + ", size="
                + (file == null ? 0 : file.getSize()) + ")");
        String url = mediaStorageService.storeImage(file, folder);
        Map<String, String> res = Map.of("url", url);
        LogHelper.logResponse(logger, res);
        return res;
    }
}