package com.chuange.diy.backend.repository;

import com.chuange.diy.backend.model.db.AddressType;
import com.chuange.diy.backend.model.db.UserAddress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserAddressRepository extends JpaRepository<UserAddress, Long> {
    List<UserAddress> findByUser_IdOrderByIsDefaultDescIdAsc(Long userId);

    List<UserAddress> findByUser_IdAndTypeOrderByIsDefaultDescIdAsc(Long userId, AddressType type);

    Optional<UserAddress> findByIdAndUser_Id(Long id, Long userId);

    boolean existsByUser_IdAndTypeAndIsDefaultTrue(Long userId, AddressType type);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE UserAddress a SET a.isDefault = false WHERE a.user.id = :userId AND a.type = :type AND a.isDefault = true")
    int clearDefaultByUserIdAndType(@Param("userId") Long userId, @Param("type") AddressType type);
}
