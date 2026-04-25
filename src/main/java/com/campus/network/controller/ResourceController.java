package com.campus.network.controller;

import com.campus.network.entity.ResourceAllocation;
import com.campus.network.entity.User;
import com.campus.network.service.ResourceAllocationService;
import com.campus.network.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/resource")
public class ResourceController {

    @Autowired
    private ResourceAllocationService resourceAllocationService;

    @Autowired
    private UserService userService;

    @GetMapping("/my")
    public String viewMyResource(Authentication authentication, Model model) {
        String username = authentication.getName();
        Optional<User> userOptional = userService.findByUsername(username);
        
        if (userOptional.isPresent()) {
            User user = userOptional.get();
            Optional<ResourceAllocation> allocationOptional = resourceAllocationService.findByUser(user);
            
            ResourceAllocation allocation;
            if (allocationOptional.isPresent()) {
                allocation = allocationOptional.get();
            } else {
                allocation = resourceAllocationService.createResourceAllocation(user);
            }
            
            model.addAttribute("allocation", allocation);
            model.addAttribute("usagePercent", calculateUsagePercent(allocation));
            
            return "resource/my-resource";
        }
        
        return "redirect:/login";
    }

    private BigDecimal calculateUsagePercent(ResourceAllocation allocation) {
        if (allocation.getMonthlyTrafficLimit() == null || 
            allocation.getMonthlyTrafficLimit().compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        
        BigDecimal usage = allocation.getCurrentMonthUsage() != null ? allocation.getCurrentMonthUsage() : BigDecimal.ZERO;
        return usage.multiply(new BigDecimal("100"))
                   .divide(allocation.getMonthlyTrafficLimit(), 2, BigDecimal.ROUND_HALF_UP);
    }

    @GetMapping("/admin/list")
    @PreAuthorize("hasRole('ADMIN')")
    public String listAllResources(Model model) {
        List<ResourceAllocation> allocations = resourceAllocationService.findAll();
        model.addAttribute("allocations", allocations);
        return "admin/resource-list";
    }

    @GetMapping("/admin/edit/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public String editResource(@PathVariable Long userId, Model model) {
        Optional<ResourceAllocation> allocationOptional = resourceAllocationService.findByUserId(userId);
        Optional<User> userOptional = userService.findById(userId);
        
        if (userOptional.isPresent()) {
            ResourceAllocation allocation;
            if (allocationOptional.isPresent()) {
                allocation = allocationOptional.get();
            } else {
                allocation = resourceAllocationService.createResourceAllocation(userOptional.get());
            }
            
            model.addAttribute("allocation", allocation);
            model.addAttribute("user", userOptional.get());
            return "admin/resource-edit";
        }
        
        return "redirect:/resource/admin/list";
    }

    @PostMapping("/admin/edit/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public String updateResource(@PathVariable Long userId,
                                 @RequestParam(required = false) BigDecimal monthlyTrafficLimit,
                                 @RequestParam(required = false) Integer bandwidthLimit) {
        
        resourceAllocationService.setCustomLimit(userId, monthlyTrafficLimit, bandwidthLimit);
        return "redirect:/resource/admin/list?updated";
    }

    @PostMapping("/admin/reset/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public String resetUserTraffic(@PathVariable Long userId) {
        Optional<ResourceAllocation> allocationOptional = resourceAllocationService.findByUserId(userId);
        if (allocationOptional.isPresent()) {
            ResourceAllocation allocation = allocationOptional.get();
            allocation.setCurrentMonthUsage(BigDecimal.ZERO);
            resourceAllocationService.updateResourceAllocation(allocation);
        }
        return "redirect:/resource/admin/list?reset";
    }
}
