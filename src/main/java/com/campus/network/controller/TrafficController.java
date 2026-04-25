package com.campus.network.controller;

import com.campus.network.entity.TrafficRecord;
import com.campus.network.entity.User;
import com.campus.network.service.TrafficMonitorService;
import com.campus.network.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/traffic")
public class TrafficController {

    @Autowired
    private TrafficMonitorService trafficMonitorService;

    @Autowired
    private UserService userService;

    @GetMapping("/monitor")
    public String viewTrafficMonitor(Authentication authentication, Model model) {
        String username = authentication.getName();
        Optional<User> userOptional = userService.findByUsername(username);
        
        if (userOptional.isPresent()) {
            User user = userOptional.get();
            
            Map<String, Object> realtimeData = trafficMonitorService.getRealtimeTraffic(user.getId());
            List<TrafficRecord> todayRecords = trafficMonitorService.getTodayTraffic(user);
            List<TrafficRecord> recentRecords = trafficMonitorService.getTrafficHistory(
                    user, 
                    LocalDateTime.now().minusHours(24), 
                    LocalDateTime.now()
            );
            
            BigDecimal todayTotal = trafficMonitorService.getTodayTotal(user);
            BigDecimal monthlyTotal = trafficMonitorService.getMonthlyTotal(user);
            
            model.addAttribute("realtimeData", realtimeData);
            model.addAttribute("todayRecords", todayRecords);
            model.addAttribute("recentRecords", recentRecords);
            model.addAttribute("todayTotal", todayTotal);
            model.addAttribute("monthlyTotal", monthlyTotal);
            model.addAttribute("unreadAlerts", trafficMonitorService.getUnreadAlerts(user));
            model.addAttribute("unreadAlertCount", trafficMonitorService.getUnreadAlertCount(user));
            
            return "traffic/monitor";
        }
        
        return "redirect:/login";
    }

    @GetMapping("/api/realtime/{userId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getRealtimeData(@PathVariable Long userId) {
        Map<String, Object> data = trafficMonitorService.getRealtimeTraffic(userId);
        return ResponseEntity.ok(data);
    }

    @GetMapping("/api/realtime/me")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getMyRealtimeData(Authentication authentication) {
        String username = authentication.getName();
        Optional<User> userOptional = userService.findByUsername(username);
        
        if (userOptional.isPresent()) {
            Map<String, Object> data = trafficMonitorService.getRealtimeTraffic(userOptional.get().getId());
            return ResponseEntity.ok(data);
        }
        
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/history")
    public String viewHistory(Authentication authentication,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
                              Model model) {
        String username = authentication.getName();
        Optional<User> userOptional = userService.findByUsername(username);
        
        if (userOptional.isPresent()) {
            User user = userOptional.get();
            
            if (startTime == null) {
                startTime = LocalDateTime.now().minusDays(7);
            }
            if (endTime == null) {
                endTime = LocalDateTime.now();
            }
            
            List<TrafficRecord> records = trafficMonitorService.getTrafficHistory(user, startTime, endTime);
            
            model.addAttribute("records", records);
            model.addAttribute("startTime", startTime);
            model.addAttribute("endTime", endTime);
            model.addAttribute("todayTotal", trafficMonitorService.getTodayTotal(user));
            model.addAttribute("monthlyTotal", trafficMonitorService.getMonthlyTotal(user));
            
            return "traffic/history";
        }
        
        return "redirect:/login";
    }

    @GetMapping("/admin/all")
    @PreAuthorize("hasRole('ADMIN')")
    public String viewAllUsersTraffic(Model model) {
        List<User> users = userService.findAllUsers();
        
        Map<Long, Map<String, Object>> trafficData = new HashMap<>();
        for (User user : users) {
            Map<String, Object> data = new HashMap<>();
            data.put("user", user);
            data.put("realtime", trafficMonitorService.getRealtimeTraffic(user.getId()));
            data.put("todayTotal", trafficMonitorService.getTodayTotal(user));
            data.put("monthlyTotal", trafficMonitorService.getMonthlyTotal(user));
            trafficData.put(user.getId(), data);
        }
        
        model.addAttribute("trafficData", trafficData.values());
        
        return "admin/traffic-all";
    }

    @GetMapping("/admin/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public String viewUserTraffic(@PathVariable Long userId,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
                                   Model model) {
        Optional<User> userOptional = userService.findById(userId);
        
        if (userOptional.isPresent()) {
            User user = userOptional.get();
            
            if (startTime == null) {
                startTime = LocalDateTime.now().minusDays(7);
            }
            if (endTime == null) {
                endTime = LocalDateTime.now();
            }
            
            List<TrafficRecord> records = trafficMonitorService.getTrafficHistory(user, startTime, endTime);
            Map<String, Object> realtimeData = trafficMonitorService.getRealtimeTraffic(userId);
            
            model.addAttribute("targetUser", user);
            model.addAttribute("records", records);
            model.addAttribute("realtimeData", realtimeData);
            model.addAttribute("startTime", startTime);
            model.addAttribute("endTime", endTime);
            model.addAttribute("todayTotal", trafficMonitorService.getTodayTotal(user));
            model.addAttribute("monthlyTotal", trafficMonitorService.getMonthlyTotal(user));
            
            return "admin/traffic-detail";
        }
        
        return "redirect:/traffic/admin/all";
    }

    @PostMapping("/alert/read/{alertId}")
    @ResponseBody
    public ResponseEntity<Void> markAlertAsRead(@PathVariable Long alertId) {
        trafficMonitorService.markAlertAsRead(alertId);
        return ResponseEntity.ok().build();
    }
}
