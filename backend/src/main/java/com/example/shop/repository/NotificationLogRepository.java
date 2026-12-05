package com.example.shop.repository;

import com.example.shop.domain.NotificationLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {

    List<NotificationLog> findByOrderIdOrderByIdDesc(Long orderId);

    /** 列表页批量取，避免 N+1；调用方按 id 倒序取每单最新一条。 */
    List<NotificationLog> findByOrderIdInOrderByIdDesc(Collection<Long> orderIds);
}
