package com.campus.network.service;

import com.campus.network.entity.ResourceAllocation;
import com.campus.network.entity.User;
import com.campus.network.entity.UserType;
import com.campus.network.repository.ResourceAllocationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class ResourceAllocationService {

    @Autowired
    private ResourceAllocationRepository resourceAllocationRepository;

    private static final BigDecimal STUDENT_MONTHLY_LIMIT = new BigDecimal("50.0");
    private static final BigDecimal TEACHER_MONTHLY_LIMIT = new BigDecimal("100.0");
    private static final Integer STUDENT_BANDWIDTH_LIMIT = 10;
    private static final Integer TEACHER_BANDWIDTH_LIMIT = 20;

    @Transactional
    public ResourceAllocation createResourceAllocation(User user) {
        ResourceAllocation allocation = new ResourceAllocation();
        allocation.setUser(user);
        allocation.setCurrentMonthUsage(BigDecimal.ZERO);
        allocation.setLastResetTime(LocalDateTime.now());

        if (user.getUserType() == UserType.STUDENT) {
            allocation.setMonthlyTrafficLimit(STUDENT_MONTHLY_LIMIT);
            allocation.setBandwidthLimit(STUDENT_BANDWIDTH_LIMIT);
        } else if (user.getUserType() == UserType.TEACHER) {
            allocation.setMonthlyTrafficLimit(TEACHER_MONTHLY_LIMIT);
            allocation.setBandwidthLimit(TEACHER_BANDWIDTH_LIMIT);
        } else {
            allocation.setMonthlyTrafficLimit(new BigDecimal("1000.0"));
            allocation.setBandwidthLimit(100);
        }

        user.setResourceAllocation(allocation);
        return resourceAllocationRepository.save(allocation);
    }

    public Optional<ResourceAllocation> findByUser(User user) {
        return resourceAllocationRepository.findByUser(user);
    }

    public Optional<ResourceAllocation> findByUserId(Long userId) {
        return resourceAllocationRepository.findByUserId(userId);
    }

    public List<ResourceAllocation> findAll() {
        return resourceAllocationRepository.findAll();
    }

    @Transactional
    public ResourceAllocation updateResourceAllocation(ResourceAllocation allocation) {
        return resourceAllocationRepository.save(allocation);
    }

    @Transactional
    public void updateTrafficUsage(Long userId, BigDecimal usage) {
        Optional<ResourceAllocation> allocationOptional = resourceAllocationRepository.findByUserId(userId);
        if (allocationOptional.isPresent()) {
            ResourceAllocation allocation = allocationOptional.get();
            allocation.setCurrentMonthUsage(allocation.getCurrentMonthUsage().add(usage));
            resourceAllocationRepository.save(allocation);
        }
    }

    public boolean isTrafficExceeded(Long userId) {
        Optional<ResourceAllocation> allocationOptional = resourceAllocationRepository.findByUserId(userId);
        if (allocationOptional.isPresent()) {
            ResourceAllocation allocation = allocationOptional.get();
            return allocation.getCurrentMonthUsage().compareTo(allocation.getMonthlyTrafficLimit()) > 0;
        }
        return false;
    }

    @Scheduled(cron = "0 0 0 1 * ?")
    @Transactional
    public void resetMonthlyUsage() {
        List<ResourceAllocation> allAllocations = resourceAllocationRepository.findAll();
        for (ResourceAllocation allocation : allAllocations) {
            allocation.setCurrentMonthUsage(BigDecimal.ZERO);
            allocation.setLastResetTime(LocalDateTime.now());
        }
        resourceAllocationRepository.saveAll(allAllocations);
    }

    @Transactional
    public void setCustomLimit(Long userId, BigDecimal monthlyLimit, Integer bandwidthLimit) {
        Optional<ResourceAllocation> allocationOptional = resourceAllocationRepository.findByUserId(userId);
        if (allocationOptional.isPresent()) {
            ResourceAllocation allocation = allocationOptional.get();
            if (monthlyLimit != null) {
                allocation.setMonthlyTrafficLimit(monthlyLimit);
            }
            if (bandwidthLimit != null) {
                allocation.setBandwidthLimit(bandwidthLimit);
            }
            resourceAllocationRepository.save(allocation);
        }
    }
}
