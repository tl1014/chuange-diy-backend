package com.chuange.diy.backend.controller;

import com.chuange.diy.backend.lib.LogHelper;
import com.chuange.diy.backend.model.db.ShopUser;
import com.chuange.diy.backend.service.CommunityService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/community")
public class CommunityController {

    private static final Logger logger = LoggerFactory.getLogger(CommunityController.class);
    private final CommunityService communityService;

    public CommunityController(CommunityService communityService) {
        this.communityService = communityService;
    }

    public record CreatePostRequest(Long designId, String title, String caption) {}

    public record CreateCommentRequest(Long parentCommentId, String content) {}

    @GetMapping("/posts")
    public Map<String, Object> listPosts(
            @RequestParam(required = false, defaultValue = "0") Integer page,
            @RequestParam(required = false, defaultValue = "12") Integer size,
            Authentication authentication) {
        LogHelper.logRequest(logger, Map.of("page", page, "size", size), "list community posts");
        ShopUser viewer = extractUser(authentication);
        Map<String, Object> res = communityService.listPosts(page, size, viewer);
        LogHelper.logResponse(logger, Map.of("totalElements", res.get("totalElements")));
        return res;
    }

    @GetMapping("/posts/{id}")
    public Map<String, Object> getPost(@PathVariable Long id, Authentication authentication) {
        LogHelper.logRequest(logger, Map.of("postId", id), "get community post detail");
        ShopUser viewer = extractUser(authentication);
        Map<String, Object> res = communityService.getPostDetail(id, viewer);
        LogHelper.logResponse(logger, Map.of("postId", id));
        return res;
    }

    @PostMapping("/posts")
    public Map<String, Object> createPost(@RequestBody CreatePostRequest req, Authentication authentication) {
        LogHelper.logRequest(logger, req, "publish community post");
        ShopUser user = extractUser(authentication);
        Map<String, Object> res = communityService.createPost(
                user,
                req != null ? req.designId() : null,
                req != null ? req.title() : null,
                req != null ? req.caption() : null
        );
        LogHelper.logResponse(logger, Map.of("postId", res.get("id")));
        return res;
    }

    @DeleteMapping("/posts/{id}")
    public Map<String, Object> deletePost(@PathVariable Long id, Authentication authentication) {
        LogHelper.logRequest(logger, Map.of("postId", id), "delete community post");
        ShopUser user = extractUser(authentication);
        communityService.deletePost(user, id);
        LogHelper.logResponse(logger, Map.of("deleted", true));
        return Map.of("deleted", true);
    }

    @PostMapping("/posts/{id}/like")
    public Map<String, Object> toggleLike(@PathVariable Long id, Authentication authentication) {
        LogHelper.logRequest(logger, Map.of("postId", id), "toggle community post like");
        ShopUser user = extractUser(authentication);
        Map<String, Object> res = communityService.toggleLike(user, id);
        LogHelper.logResponse(logger, res);
        return res;
    }

    @PostMapping("/posts/{id}/comments")
    public Map<String, Object> addComment(@PathVariable Long id,
                                          @RequestBody CreateCommentRequest req,
                                          Authentication authentication) {
        LogHelper.logRequest(logger, Map.of("postId", id, "parentCommentId", req != null ? req.parentCommentId() : null), "add community comment");
        ShopUser user = extractUser(authentication);
        Map<String, Object> res = communityService.addComment(
                user,
                id,
                req != null ? req.parentCommentId() : null,
                req != null ? req.content() : null
        );
        LogHelper.logResponse(logger, Map.of("commentId", res.get("id")));
        return res;
    }

    @DeleteMapping("/comments/{id}")
    public Map<String, Object> deleteComment(@PathVariable Long id, Authentication authentication) {
        LogHelper.logRequest(logger, Map.of("commentId", id), "delete community comment");
        ShopUser user = extractUser(authentication);
        communityService.deleteComment(user, id);
        LogHelper.logResponse(logger, Map.of("deleted", true));
        return Map.of("deleted", true);
    }

    @GetMapping("/replies/mine")
    public List<Map<String, Object>> myReplies(Authentication authentication) {
        LogHelper.logRequest(logger, "list received community replies");
        ShopUser user = extractUser(authentication);
        List<Map<String, Object>> res = communityService.listReceivedReplies(user);
        LogHelper.logResponse(logger, Map.of("count", res.size()));
        return res;
    }

    private ShopUser extractUser(Authentication authentication) {
        return (authentication != null && authentication.getPrincipal() instanceof ShopUser u) ? u : null;
    }
}
