package com.chuange.diy.backend.repository;

import com.chuange.diy.backend.model.db.DesignSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DesignSnapshotRepository extends JpaRepository<DesignSnapshot, Long> {
    Optional<DesignSnapshot> findByContentHash(String contentHash);

    Optional<DesignSnapshot> findByShareCode(String shareCode);
}
