package com.chuange.diy.backend.repository;

import com.chuange.diy.backend.model.db.UserDesign;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserDesignRepository extends JpaRepository<UserDesign, Long> {
    List<UserDesign> findByUser_IdAndDeletedAtIsNullOrderByIdDesc(Long userId);

    long countByUser_IdAndDeletedAtIsNull(Long userId);

    Optional<UserDesign> findByIdAndUser_IdAndDeletedAtIsNull(Long id, Long userId);
}
