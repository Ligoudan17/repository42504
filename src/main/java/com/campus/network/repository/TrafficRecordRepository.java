package com.campus.network.repository;

import com.campus.network.entity.TrafficRecord;
import com.campus.network.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TrafficRecordRepository extends JpaRepository<TrafficRecord, Long> {

    List<TrafficRecord> findByUserOrderByRecordTimeDesc(User user);

    Page<TrafficRecord> findByUserOrderByRecordTimeDesc(User user, Pageable pageable);

    List<TrafficRecord> findByUserAndRecordTimeBetweenOrderByRecordTimeDesc(
            User user, LocalDateTime startTime, LocalDateTime endTime);

    @Query("SELECT SUM(tr.totalBytes) FROM TrafficRecord tr WHERE tr.user = :user AND tr.recordTime BETWEEN :startTime AND :endTime")
    Double sumTotalBytesByUserAndTimeBetween(
            @Param("user") User user,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    @Query("SELECT tr FROM TrafficRecord tr WHERE tr.recordTime >= :time ORDER BY tr.recordTime DESC")
    List<TrafficRecord> findRecentRecords(@Param("time") LocalDateTime time);

    List<TrafficRecord> findTop100ByOrderByRecordTimeDesc();
}
