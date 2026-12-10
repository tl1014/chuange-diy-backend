package com.chuange.diy.backend.repository;

import com.chuange.diy.backend.model.db.CommunityComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CommunityCommentRepository extends JpaRepository<CommunityComment, Long> {
    List<CommunityComment> findByPost_IdAndDeletedAtIsNullOrderByIdAsc(Long postId);

    Optional<CommunityComment> findByIdAndDeletedAtIsNull(Long id);

    @Query("""
            SELECT c FROM CommunityComment c
            WHERE c.deletedAt IS NULL
              AND c.post.deletedAt IS NULL
              AND c.author.id <> :userId
              AND (c.post.author.id = :userId OR (c.replyToUser IS NOT NULL AND c.replyToUser.id = :userId))
            ORDER BY c.id DESC
            """)
    List<CommunityComment> findReceivedReplies(@Param("userId") Long userId);
}
