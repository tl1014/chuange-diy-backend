package com.chuange.diy.backend.service;

import com.chuange.diy.backend.model.db.CommunityComment;
import com.chuange.diy.backend.model.db.CommunityLike;
import com.chuange.diy.backend.model.db.CommunityPost;
import com.chuange.diy.backend.model.db.ShopUser;
import com.chuange.diy.backend.model.db.UserDesign;
import com.chuange.diy.backend.model.dto.DesignResponse;
import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;
import com.chuange.diy.backend.repository.CommunityCommentRepository;
import com.chuange.diy.backend.repository.CommunityLikeRepository;
import com.chuange.diy.backend.repository.CommunityPostRepository;
import com.chuange.diy.backend.repository.ShopUserRepository;
import com.chuange.diy.backend.repository.UserDesignRepository;
import com.chuange.diy.backend.service.validator.CommunityValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.chuange.diy.backend.model.exception.AppError.ERROR1407;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1601;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1602;
import static com.chuange.diy.backend.model.exception.AppError.ERROR310;
import static com.chuange.diy.backend.model.exception.AppError.ERROR403;

@Service
public class CommunityService {

    private static final Logger logger = LoggerFactory.getLogger(CommunityService.class);
    private static final int DEFAULT_PAGE_SIZE = 12;
    private static final int MAX_PAGE_SIZE = 50;

    private final CommunityPostRepository postRepository;
    private final CommunityLikeRepository likeRepository;
    private final CommunityCommentRepository commentRepository;
    private final UserDesignRepository userDesignRepository;
    private final ShopUserRepository userRepository;
    private final DesignService designService;

    public CommunityService(CommunityPostRepository postRepository,
                            CommunityLikeRepository likeRepository,
                            CommunityCommentRepository commentRepository,
                            UserDesignRepository userDesignRepository,
                            ShopUserRepository userRepository,
                            DesignService designService) {
        this.postRepository = postRepository;
        this.likeRepository = likeRepository;
        this.commentRepository = commentRepository;
        this.userDesignRepository = userDesignRepository;
        this.userRepository = userRepository;
        this.designService = designService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> listPosts(Integer page, Integer size, ShopUser viewer) {
        int safePage = (page == null || page < 0) ? 0 : page;
        int safeSize = (size == null || size < 1) ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);

        Page<CommunityPost> pageResult = postRepository.findByDeletedAtIsNullOrderByIdDesc(
                PageRequest.of(safePage, safeSize)
        );

        Set<Long> likedPostIds = new HashSet<>();
        if (viewer != null && !pageResult.isEmpty()) {
            List<Long> postIds = pageResult.getContent().stream().map(p -> p.id).toList();
            for (CommunityLike like : likeRepository.findByUser_IdAndPost_IdIn(viewer.id, postIds)) {
                likedPostIds.add(like.post.id);
            }
        }

        List<Map<String, Object>> content = new ArrayList<>(pageResult.getNumberOfElements());
        for (CommunityPost post : pageResult.getContent()) {
            content.add(toPostSummary(post, viewer, likedPostIds.contains(post.id)));
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("content", content);
        res.put("page", pageResult.getNumber());
        res.put("size", pageResult.getSize());
        res.put("totalElements", pageResult.getTotalElements());
        res.put("totalPages", pageResult.getTotalPages());
        return res;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPostDetail(Long postId, ShopUser viewer) {
        CommunityPost post = postRepository.findByIdAndDeletedAtIsNull(postId)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1601, 404));

        boolean liked = viewer != null && likeRepository.findByPost_IdAndUser_Id(post.id, viewer.id).isPresent();
        Map<String, Object> summary = toPostSummary(post, viewer, liked);

        DesignResponse design = designService.getByShareCode(post.snapshot.shareCode);
        design.wristCm = post.wristCm;
        design.title = post.title;

        List<CommunityComment> rawComments = commentRepository.findByPost_IdAndDeletedAtIsNullOrderByIdAsc(post.id);
        List<Map<String, Object>> comments = new ArrayList<>(rawComments.size());
        for (CommunityComment c : rawComments) {
            comments.add(toCommentPayload(c, viewer));
        }

        Map<String, Object> res = new LinkedHashMap<>(summary);
        res.put("design", design);
        res.put("comments", comments);
        return res;
    }

    @Transactional
    public Map<String, Object> createPost(ShopUser principal, Long designId, String title, String caption) {
        ShopUser author = requireUser(principal);
        CommunityValidator.validateCreatePost(designId, title, caption);

        UserDesign userDesign = userDesignRepository.findByIdAndUser_IdAndDeletedAtIsNull(designId, author.id)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1407, 404));

        CommunityPost post = new CommunityPost();
        post.author = author;
        post.userDesign = userDesign;
        post.snapshot = userDesign.snapshot;
        post.title = (title == null || title.isBlank()) ? userDesign.title : title.trim();
        post.caption = (caption == null || caption.isBlank()) ? null : caption.trim();
        post.wristCm = userDesign.wristCm;
        CommunityPost saved = postRepository.save(post);

        if (!userDesign.isPublic) {
            userDesign.isPublic = true;
            userDesignRepository.save(userDesign);
        }

        logger.info("Published community post id={} from userDesignId={} by userId={}", saved.id, userDesign.id, author.id);
        return toPostSummary(saved, author, false);
    }

    @Transactional
    public void deletePost(ShopUser principal, Long postId) {
        ShopUser user = requireUser(principal);
        CommunityPost post = postRepository.findByIdAndDeletedAtIsNull(postId)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1601, 404));

        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.role);
        if (!isAdmin && !post.author.id.equals(user.id)) {
            throw new ServiceExceptionResponse(ERROR403, 403);
        }

        post.deletedAt = LocalDateTime.now();
        postRepository.save(post);
        logger.info("Soft-deleted community post id={} by userId={}", postId, user.id);
    }

    @Transactional
    public Map<String, Object> toggleLike(ShopUser principal, Long postId) {
        ShopUser user = requireUser(principal);
        CommunityPost post = postRepository.findByIdAndDeletedAtIsNull(postId)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1601, 404));

        CommunityLike existing = likeRepository.findByPost_IdAndUser_Id(post.id, user.id).orElse(null);
        boolean liked;
        if (existing != null) {
            likeRepository.delete(existing);
            post.likeCount = Math.max(0, post.likeCount - 1);
            liked = false;
        } else {
            CommunityLike like = new CommunityLike();
            like.post = post;
            like.user = user;
            likeRepository.save(like);
            post.likeCount = post.likeCount + 1;
            liked = true;
        }
        postRepository.save(post);
        return Map.of("postId", post.id, "liked", liked, "likeCount", post.likeCount);
    }

    @Transactional
    public Map<String, Object> addComment(ShopUser principal, Long postId, Long parentCommentId, String content) {
        ShopUser author = requireUser(principal);
        CommunityValidator.validateComment(content);

        CommunityPost post = postRepository.findByIdAndDeletedAtIsNull(postId)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1601, 404));

        CommunityComment parent = null;
        if (parentCommentId != null) {
            parent = commentRepository.findByIdAndDeletedAtIsNull(parentCommentId)
                    .orElseThrow(() -> new ServiceExceptionResponse(ERROR1602, 404));
            if (!parent.post.id.equals(post.id)) {
                throw new ServiceExceptionResponse(ERROR1602, 400, "Parent comment does not belong to this post");
            }
        }

        CommunityComment comment = new CommunityComment();
        comment.post = post;
        comment.author = author;
        comment.parentComment = parent;
        comment.replyToUser = parent != null ? parent.author : post.author;
        comment.content = content.trim();
        CommunityComment saved = commentRepository.save(comment);

        post.commentCount = post.commentCount + 1;
        postRepository.save(post);

        logger.info("Added community comment id={} on postId={} by userId={}", saved.id, post.id, author.id);
        return toCommentPayload(saved, author);
    }

    @Transactional
    public void deleteComment(ShopUser principal, Long commentId) {
        ShopUser user = requireUser(principal);
        CommunityComment comment = commentRepository.findByIdAndDeletedAtIsNull(commentId)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1602, 404));

        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.role);
        boolean isCommentAuthor = comment.author.id.equals(user.id);
        boolean isPostAuthor = comment.post.author.id.equals(user.id);
        if (!isAdmin && !isCommentAuthor && !isPostAuthor) {
            throw new ServiceExceptionResponse(ERROR403, 403);
        }

        comment.deletedAt = LocalDateTime.now();
        commentRepository.save(comment);

        CommunityPost post = comment.post;
        post.commentCount = Math.max(0, post.commentCount - 1);
        postRepository.save(post);
        logger.info("Soft-deleted community comment id={} by userId={}", commentId, user.id);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listReceivedReplies(ShopUser principal) {
        ShopUser user = requireUser(principal);
        List<CommunityComment> replies = commentRepository.findReceivedReplies(user.id);
        List<Map<String, Object>> result = new ArrayList<>(replies.size());
        for (CommunityComment c : replies) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", c.id);
            item.put("postId", c.post.id);
            item.put("postTitle", c.post.title);
            item.put("postImageUrl", c.post.snapshot != null ? c.post.snapshot.imageUrl : null);
            item.put("authorId", c.author.id);
            item.put("authorName", displayUserName(c.author));
            item.put("parentCommentId", c.parentComment != null ? c.parentComment.id : null);
            item.put("parentContent", c.parentComment != null ? c.parentComment.content : null);
            item.put("content", c.content);
            item.put("createdAt", c.createdAt);
            result.add(item);
        }
        return result;
    }

    private ShopUser requireUser(ShopUser principal) {
        if (principal == null) {
            throw new ServiceExceptionResponse(ERROR310, 401);
        }
        return userRepository.findById(principal.id)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR310, 401));
    }

    private Map<String, Object> toPostSummary(CommunityPost post, ShopUser viewer, boolean likedByMe) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", post.id);
        map.put("title", post.title);
        map.put("caption", post.caption == null ? "" : post.caption);
        map.put("wristCm", post.wristCm);
        map.put("imageUrl", post.snapshot != null ? post.snapshot.imageUrl : null);
        map.put("shareCode", post.snapshot != null ? post.snapshot.shareCode : null);
        map.put("authorId", post.author.id);
        map.put("authorName", displayUserName(post.author));
        map.put("likeCount", post.likeCount);
        map.put("commentCount", post.commentCount);
        map.put("likedByMe", likedByMe);
        map.put("isOwner", viewer != null && (post.author.id.equals(viewer.id) || "ADMIN".equalsIgnoreCase(viewer.role)));
        map.put("createdAt", post.createdAt);
        return map;
    }

    private Map<String, Object> toCommentPayload(CommunityComment c, ShopUser viewer) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", c.id);
        map.put("postId", c.post.id);
        map.put("authorId", c.author.id);
        map.put("authorName", displayUserName(c.author));
        map.put("parentCommentId", c.parentComment != null ? c.parentComment.id : null);
        map.put("replyToUserName", c.parentComment != null && c.replyToUser != null ? displayUserName(c.replyToUser) : null);
        map.put("content", c.content);
        map.put("canDelete", viewer != null && (
                c.author.id.equals(viewer.id)
                        || c.post.author.id.equals(viewer.id)
                        || "ADMIN".equalsIgnoreCase(viewer.role)
        ));
        map.put("createdAt", c.createdAt);
        return map;
    }

    private static String displayUserName(ShopUser u) {
        if (u == null) return "";
        if (u.name != null && !u.name.isBlank()) return u.name;
        return u.username == null ? "" : u.username;
    }
}
