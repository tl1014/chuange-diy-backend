package com.chuange.diy.backend.model.db;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import org.hibernate.annotations.SQLRestriction;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "shop_user")
public class ShopUser {
 @Id
 @GeneratedValue(strategy = GenerationType.IDENTITY)
 public Long id;

 @Column(unique = true, length = 60)
 public String username;

 @Column(unique = true, length = 120)
 public String email;

 @Column(name = "password_hash", length = 120)
 public String passwordHash;

 @Column(nullable = false, length = 20)
 public String role = "USER";

 @Column(nullable = false, length = 80)
 public String name;

 @Column(name = "phone_country_code", length = 10)
 public String phoneCountryCode;

 @Column(nullable = false, length = 30)
 public String phone = "";

 @JsonIgnore
 @OneToMany(mappedBy = "user", orphanRemoval = true, cascade = CascadeType.ALL)
 @SQLRestriction("address_type = 'SHIPPING'")
 @OrderBy("isDefault DESC, id ASC")
 public Set<UserAddress> shippingAddresses = new HashSet<>();

 @JsonIgnore
 @OneToMany(mappedBy = "user", orphanRemoval = true, cascade = CascadeType.ALL)
 @SQLRestriction("address_type = 'BILLING'")
 @OrderBy("isDefault DESC, id ASC")
 public Set<UserAddress> billingAddresses = new HashSet<>();

 @Column(name = "created_at", nullable = false, updatable = false)
 public LocalDateTime createdAt;

 @PrePersist
 protected void onCreate() {
  if (createdAt == null) {
   createdAt = LocalDateTime.now();
  }
  if (role == null || role.isBlank()) {
   role = "USER";
  }
  if (phone == null) {
   phone = "";
  }
 }
}