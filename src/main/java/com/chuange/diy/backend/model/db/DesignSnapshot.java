package com.chuange.diy.backend.model.db;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "design_snapshot")
public class DesignSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "share_code", nullable = false, unique = true, length = 32)
    public String shareCode;

    @Column(name = "content_hash", nullable = false, unique = true, length = 64)
    public String contentHash;

    @Column(name = "items_json", nullable = false, columnDefinition = "text")
    public String itemsJson;

    @Column(name = "image_url", length = 500)
    public String imageUrl;

    @Column(name = "created_at", nullable = false, updatable = false)
    public LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
