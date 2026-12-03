package com.chuange.diy.backend.repository;

import com.chuange.diy.backend.model.db.AddressType;
import com.chuange.diy.backend.model.db.UserAddress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserAddressRepository extends JpaRepository<UserAddress, Long> {
    List<UserAddress> findByUser_IdOrderByIsDefaultDescIdAsc(Long userId);

    List<UserAddress> findByUser_IdAndTypeOrderByIsDefaultDescIdAsc(Long userId, AddressType type);
}
