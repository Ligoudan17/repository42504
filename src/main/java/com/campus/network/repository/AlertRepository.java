package com.campus.network.repository;

import com.campus.network.entity.Alert;
import com.campus.network.entity.AlertLevel;
import com.campus.network.entity.AlertType;
import com.campus.network.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AlertRepository extends JpaRepository<Alert, Long> {

    List<Alert> findByUserOrderByAlertTimeDesc(User user);

    List<Alert> findByUserAndReadFalseOrderByAlertTimeDesc(User user);

    List<Alert> findByAlertType(AlertType alertType);

    List<Alert> findByLevel(AlertLevel level);

    List<Alert> findByAlertTimeBetweenOrderByAlertTimeDesc(LocalDateTime startTime, LocalDateTime endTime);

    long countByReadFalse();

    long countByUserAndReadFalse(User user);
}
