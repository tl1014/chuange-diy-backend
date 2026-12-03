package com.chuange.diy.backend.model.db;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_design")
public class UserDesign {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", nullable = false)
    public ShopUser user;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "snapshot_id", nullable = false)
    public DesignSnapshot snapshot;

    @Column(nullable = false, length = 100)
    public String title;

    @Column(name = "wrist_cm", nullable = false, precision = 5, scale = 2)
    public BigDecimal wristCm;

    @Column(name = "is_public", nullable = false)
    public boolean isPublic = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    public LocalDateTime createdAt;

    @Column(name = "deleted_at")
    public LocalDateTime deletedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
