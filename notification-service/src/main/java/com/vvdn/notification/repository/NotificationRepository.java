package com.vvdn.notification.repository;

import com.vvdn.notification.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification,Long> {
    List<Notification> findByEmployeeIdOrderByIdDesc(Long employeeId);
    List<Notification> findTop50ByOrderByIdDesc();
    boolean existsByEmployeeIdAndType(Long employeeId,String type);
}
