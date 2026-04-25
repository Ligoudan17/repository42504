package com.campus.network.service;

import com.campus.network.entity.*;
import com.campus.network.repository.AlertRepository;
import com.campus.network.repository.TrafficRecordRepository;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TrafficMonitorService {

    @Autowired
    private TrafficRecordRepository trafficRecordRepository;

    @Autowired
    private AlertRepository alertRepository;

    @Autowired
    private ResourceAllocationService resourceAllocationService;

    @Autowired
    private UserService userService;

    private final Map<Long, Bucket> userBuckets = new ConcurrentHashMap<>();
    private final Map<Long, TrafficSnapshot> userTrafficSnapshots = new ConcurrentHashMap<>();

    private static class TrafficSnapshot {
        long bytes;
        LocalDateTime time;
        int rate;

        TrafficSnapshot(long bytes, LocalDateTime time) {
            this.bytes = bytes;
            this.time = time;
        }
    }

    @Transactional
    public void recordTraffic(User user, long uploadBytes, long downloadBytes, 
                              int uploadRate, int downloadRate) {
        TrafficRecord record = new TrafficRecord();
        record.setUser(user);
        record.setUploadBytes(BigDecimal.valueOf(uploadBytes).divide(BigDecimal.valueOf(1024 * 1024), 6, RoundingMode.HALF_UP));
        record.setDownloadBytes(BigDecimal.valueOf(downloadBytes).divide(BigDecimal.valueOf(1024 * 1024), 6, RoundingMode.HALF_UP));
        record.setTotalBytes(BigDecimal.valueOf(uploadBytes + downloadBytes).divide(BigDecimal.valueOf(1024 * 1024), 6, RoundingMode.HALF_UP));
        record.setUploadRate(uploadRate);
        record.setDownloadRate(downloadRate);
        record.setRecordTime(LocalDateTime.now());

        trafficRecordRepository.save(record);

        resourceAllocationService.updateTrafficUsage(user.getId(), record.getTotalBytes());

        updateTrafficSnapshot(user.getId(), uploadBytes + downloadBytes);

        checkTrafficExceeded(user);
    }

    private void updateTrafficSnapshot(Long userId, long bytes) {
        LocalDateTime now = LocalDateTime.now();
        TrafficSnapshot snapshot = userTrafficSnapshots.get(userId);
        
        if (snapshot == null) {
            userTrafficSnapshots.put(userId, new TrafficSnapshot(bytes, now));
        } else {
            Duration duration = Duration.between(snapshot.time, now);
            if (duration.getSeconds() > 0) {
                long deltaBytes = bytes - snapshot.bytes;
                if (deltaBytes > 0) {
                    int rate = (int) (deltaBytes / duration.getSeconds());
                    snapshot.rate = rate;
                }
            }
            snapshot.bytes = bytes;
            snapshot.time = now;
        }
    }

    public int getCurrentRate(Long userId) {
        TrafficSnapshot snapshot = userTrafficSnapshots.get(userId);
        return snapshot != null ? snapshot.rate : 0;
    }

    public Map<String, Object> getRealtimeTraffic(Long userId) {
        Map<String, Object> result = new HashMap<>();
        int rate = getCurrentRate(userId);
        
        Optional<User> userOptional = userService.findById(userId);
        if (userOptional.isPresent()) {
            Optional<ResourceAllocation> allocationOptional = resourceAllocationService.findByUser(userOptional.get());
            
            result.put("rate", rate);
            result.put("rateMBps", String.format("%.2f", rate / (1024.0 * 1024.0)));
            
            if (allocationOptional.isPresent()) {
                ResourceAllocation allocation = allocationOptional.get();
                result.put("bandwidthLimit", allocation.getBandwidthLimit());
                result.put("currentUsage", allocation.getCurrentMonthUsage());
                result.put("monthlyLimit", allocation.getMonthlyTrafficLimit());
            }
        }
        
        return result;
    }

    public List<TrafficRecord> getTrafficHistory(User user, LocalDateTime startTime, LocalDateTime endTime) {
        return trafficRecordRepository.findByUserAndRecordTimeBetweenOrderByRecordTimeDesc(user, startTime, endTime);
    }

    public List<TrafficRecord> getTodayTraffic(User user) {
        LocalDateTime startOfDay = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime endOfDay = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);
        return getTrafficHistory(user, startOfDay, endOfDay);
    }

    public List<TrafficRecord> getMonthlyTraffic(User user) {
        LocalDate now = LocalDate.now();
        LocalDateTime startOfMonth = LocalDateTime.of(now.with(TemporalAdjusters.firstDayOfMonth()), LocalTime.MIN);
        LocalDateTime endOfMonth = LocalDateTime.of(now.with(TemporalAdjusters.lastDayOfMonth()), LocalTime.MAX);
        return getTrafficHistory(user, startOfMonth, endOfMonth);
    }

    public BigDecimal getTodayTotal(User user) {
        List<TrafficRecord> records = getTodayTraffic(user);
        return records.stream()
                .map(TrafficRecord::getTotalBytes)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getMonthlyTotal(User user) {
        List<TrafficRecord> records = getMonthlyTraffic(user);
        return records.stream()
                .map(TrafficRecord::getTotalBytes)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional
    public void checkTrafficExceeded(User user) {
        boolean exceeded = resourceAllocationService.isTrafficExceeded(user.getId());
        
        if (exceeded) {
            boolean alertExists = alertRepository.findByUserAndReadFalse(user).stream()
                    .anyMatch(alert -> alert.getAlertType() == AlertType.TRAFFIC_EXCEEDED);
            
            if (!alertExists) {
                Alert alert = new Alert();
                alert.setUser(user);
                alert.setAlertType(AlertType.TRAFFIC_EXCEEDED);
                alert.setLevel(AlertLevel.WARNING);
                alert.setMessage("您的本月流量已超出限额，请及时充值或联系管理员。");
                alert.setRead(false);
                alert.setAlertTime(LocalDateTime.now());
                
                alertRepository.save(alert);
            }
        }
    }

    public List<Alert> getUnreadAlerts(User user) {
        return alertRepository.findByUserAndReadFalseOrderByAlertTimeDesc(user);
    }

    public long getUnreadAlertCount(User user) {
        return alertRepository.countByUserAndReadFalse(user);
    }

    @Transactional
    public void markAlertAsRead(Long alertId) {
        alertRepository.findById(alertId).ifPresent(alert -> {
            alert.setRead(true);
            alertRepository.save(alert);
        });
    }

    public Bucket getUserBucket(Long userId) {
        return userBuckets.computeIfAbsent(userId, id -> {
            Optional<User> userOptional = userService.findById(id);
            if (userOptional.isPresent()) {
                Optional<ResourceAllocation> allocationOptional = resourceAllocationService.findByUser(userOptional.get());
                if (allocationOptional.isPresent()) {
                    ResourceAllocation allocation = allocationOptional.get();
                    int bandwidthLimit = allocation.getBandwidthLimit() != null ? allocation.getBandwidthLimit() : 10;
                    
                    long capacity = bandwidthLimit * 1024L * 1024L;
                    Refill refill = Refill.greedy(capacity, Duration.ofSeconds(1));
                    Bandwidth limit = Bandwidth.classic(capacity, refill);
                    return Bucket.builder().addLimit(limit).build();
                }
            }
            
            long defaultCapacity = 10 * 1024L * 1024L;
            Refill refill = Refill.greedy(defaultCapacity, Duration.ofSeconds(1));
            Bandwidth limit = Bandwidth.classic(defaultCapacity, refill);
            return Bucket.builder().addLimit(limit).build();
        });
    }

    @Scheduled(fixedRate = 60000)
    public void generateDemoTraffic() {
        List<User> users = userService.findAllUsers();
        Random random = new Random();
        
        for (User user : users) {
            if (user.isEnabled()) {
                long uploadBytes = random.nextInt(100 * 1024);
                long downloadBytes = random.nextInt(500 * 1024);
                int uploadRate = random.nextInt(1000);
                int downloadRate = random.nextInt(5000);
                
                recordTraffic(user, uploadBytes, downloadBytes, uploadRate, downloadRate);
            }
        }
    }
}
