package com.chuange.diy.backend.model.db;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "community_post")
public class CommunityPost {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "author_id", nullable = false)
    public ShopUser author;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "user_design_id", nullable = false)
    public UserDesign userDesign;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "snapshot_id", nullable = false)
    public DesignSnapshot snapshot;

    @Column(nullable = false, length = 100)
    public String title;

    @Column(length = 500)
    public String caption;

    @Column(name = "wrist_cm", nullable = false, precision = 5, scale = 2)
    public BigDecimal wristCm;

    @Column(name = "like_count", nullable = false)
    public int likeCount = 0;

    @Column(name = "comment_count", nullable = false)
    public int commentCount = 0;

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
