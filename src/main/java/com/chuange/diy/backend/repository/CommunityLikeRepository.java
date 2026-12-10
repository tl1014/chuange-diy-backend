package com.chuange.diy.backend.repository;

import com.chuange.diy.backend.model.db.CommunityLike;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CommunityLikeRepository extends JpaRepository<CommunityLike, Long> {
    Optional<CommunityLike> findByPost_IdAndUser_Id(Long postId, Long userId);

    List<CommunityLike> findByUser_IdAndPost_IdIn(Long userId, Collection<Long> postIds);
}
