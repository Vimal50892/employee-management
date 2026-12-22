package com.vvdn.notification.repository;

import com.vvdn.notification.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification,Long> {
    List<Notification> findByEmployeeIdOrderByIdDesc(Long employeeId);
    List<Notification> findTop50ByOrderByIdDesc();

    @Modifying
    @Query(value = """
            INSERT INTO notification (employee_id, recipient, type)
            VALUES (?1, ?2, ?3)
            ON CONFLICT (employee_id, type) DO NOTHING
            """, nativeQuery = true)
    void insertIfAbsent(Long employeeId, String recipient, String type);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Notification findByEmployeeIdAndType(Long employeeId, String type);
}
