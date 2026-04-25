package com.campus.network.entity;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "resource_allocations")
public class ResourceAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "user_id", unique = true)
    private User user;

    @Column(precision = 15, scale = 2)
    private BigDecimal monthlyTrafficLimit;

    @Column(precision = 15, scale = 2)
    private BigDecimal currentMonthUsage;

    private Integer bandwidthLimit;

    private Integer currentBandwidth;

    private LocalDateTime lastResetTime;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (currentMonthUsage == null) {
            currentMonthUsage = BigDecimal.ZERO;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public ResourceAllocation() {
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

    public BigDecimal getMonthlyTrafficLimit() {
        return monthlyTrafficLimit;
    }

    public void setMonthlyTrafficLimit(BigDecimal monthlyTrafficLimit) {
        this.monthlyTrafficLimit = monthlyTrafficLimit;
    }

    public BigDecimal getCurrentMonthUsage() {
        return currentMonthUsage;
    }

    public void setCurrentMonthUsage(BigDecimal currentMonthUsage) {
        this.currentMonthUsage = currentMonthUsage;
    }

    public Integer getBandwidthLimit() {
        return bandwidthLimit;
    }

    public void setBandwidthLimit(Integer bandwidthLimit) {
        this.bandwidthLimit = bandwidthLimit;
    }

    public Integer getCurrentBandwidth() {
        return currentBandwidth;
    }

    public void setCurrentBandwidth(Integer currentBandwidth) {
        this.currentBandwidth = currentBandwidth;
    }

    public LocalDateTime getLastResetTime() {
        return lastResetTime;
    }

    public void setLastResetTime(LocalDateTime lastResetTime) {
        this.lastResetTime = lastResetTime;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
