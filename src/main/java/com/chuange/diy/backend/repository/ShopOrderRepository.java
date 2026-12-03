
package com.chuange.diy.backend.repository;

import com.chuange.diy.backend.model.db.ShopOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ShopOrderRepository extends JpaRepository<ShopOrder, Long> {
    boolean existsByOrderNo(String orderNo);

    List<ShopOrder> findByUser_IdOrderByIdDesc(Long userId);
}
