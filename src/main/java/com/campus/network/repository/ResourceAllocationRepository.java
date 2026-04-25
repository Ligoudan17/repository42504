package com.campus.network.repository;

import com.campus.network.entity.ResourceAllocation;
import com.campus.network.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ResourceAllocationRepository extends JpaRepository<ResourceAllocation, Long> {

    Optional<ResourceAllocation> findByUser(User user);

    Optional<ResourceAllocation> findByUserId(Long userId);
}
