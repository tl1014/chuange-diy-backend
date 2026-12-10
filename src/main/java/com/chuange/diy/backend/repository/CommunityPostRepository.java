package com.chuange.diy.backend.repository;

import com.chuange.diy.backend.model.db.CommunityPost;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CommunityPostRepository extends JpaRepository<CommunityPost, Long> {
    Page<CommunityPost> findByDeletedAtIsNullOrderByIdDesc(Pageable pageable);

    Optional<CommunityPost> findByIdAndDeletedAtIsNull(Long id);
}
