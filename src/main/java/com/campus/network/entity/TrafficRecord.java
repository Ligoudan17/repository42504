package com.campus.network.entity;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "traffic_records")
public class TrafficRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(precision = 15, scale = 2)
    private BigDecimal uploadBytes;

    @Column(precision = 15, scale = 2)
    private BigDecimal downloadBytes;

    @Column(precision = 15, scale = 2)
    private BigDecimal totalBytes;

    private Integer uploadRate;

    private Integer downloadRate;

    private LocalDateTime recordTime;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (recordTime == null) {
            recordTime = LocalDateTime.now();
        }
    }

    public TrafficRecord() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public BigDecimal getUploadBytes() {
        return uploadBytes;
    }

    public void setUploadBytes(BigDecimal uploadBytes) {
        this.uploadBytes = uploadBytes;
    }

    public BigDecimal getDownloadBytes() {
        return downloadBytes;
    }

    public void setDownloadBytes(BigDecimal downloadBytes) {
        this.downloadBytes = downloadBytes;
    }

    public BigDecimal getTotalBytes() {
        return totalBytes;
    }

    public void setTotalBytes(BigDecimal totalBytes) {
        this.totalBytes = totalBytes;
    }

    public Integer getUploadRate() {
        return uploadRate;
    }

    public void setUploadRate(Integer uploadRate) {
        this.uploadRate = uploadRate;
    }

    public Integer getDownloadRate() {
        return downloadRate;
    }

    public void setDownloadRate(Integer downloadRate) {
        this.downloadRate = downloadRate;
    }

    public LocalDateTime getRecordTime() {
        return recordTime;
    }

    public void setRecordTime(LocalDateTime recordTime) {
        this.recordTime = recordTime;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
