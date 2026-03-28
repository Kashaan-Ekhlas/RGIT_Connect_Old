package com.rgitconnect.admin;

import com.rgitconnect.common.CurrentUserService;
import com.rgitconnect.resource.ResourceEntity;
import com.rgitconnect.resource.ResourceRepository;
import com.rgitconnect.user.User;
import com.rgitconnect.user.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Controller
@RequestMapping("/api/admin")
public class AdminController {

    private final UserRepository userRepository;
    private final ResourceRepository resourceRepository;
    private final CurrentUserService currentUserService;

    public AdminController(UserRepository userRepository, ResourceRepository resourceRepository, CurrentUserService currentUserService) {
        this.userRepository = userRepository;
        this.resourceRepository = resourceRepository;
        this.currentUserService = currentUserService;
    }

    @PostMapping("/make-admin")
    @ResponseBody
    public ResponseEntity<?> makeAdmin(@RequestBody Map<String, String> payload) {
        User currentUser = currentUserService.getCurrentUserOrThrow();
        if (!currentUser.getIsAdmin()) {
            return ResponseEntity.status(403).body(Map.of("error", "Admin access required"));
        }
        
        String email = payload.get("email");
        if (email == null || email.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email is required"));
        }
        
        User targetUser = userRepository.findByEmail(email).orElse(null);
        if (targetUser == null) {
            return ResponseEntity.status(404).body(Map.of("error", "User not found"));
        }
        
        targetUser.setIsAdmin(true);
        userRepository.save(targetUser);
        return ResponseEntity.ok(Map.of("message", "User promoted to admin"));
    }

    @GetMapping("/pending-resources")
    @ResponseBody
    public ResponseEntity<?> getPendingResources() {
        try {
            User currentUser = currentUserService.getCurrentUserOrThrow();
            if (!currentUser.getIsAdmin()) {
                return ResponseEntity.status(403).body(Map.of("error", "Admin access required"));
            }
            
            return ResponseEntity.ok(resourceRepository.findByApprovedFalse());
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "Internal server error: " + e.getMessage()));
        }
    }

    @PostMapping("/approve-resource/{resourceId}")
    @ResponseBody
    public ResponseEntity<?> approveResource(@PathVariable("resourceId") Integer resourceId) {
        try {
            User currentUser = currentUserService.getCurrentUserOrThrow();
            if (!currentUser.getIsAdmin()) {
                return ResponseEntity.status(403).body(Map.of("error", "Admin access required"));
            }
            ResourceEntity resource = resourceRepository.findById(resourceId).orElse(null);
            if (resource == null) {
                return ResponseEntity.status(404).body(Map.of("error", "Resource not found"));
            }
            resource.setApproved(true);
            resourceRepository.save(resource);
            return ResponseEntity.ok(Map.of("message", "Resource approved"));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "Internal error: " + e.getMessage()));
        }
    }
}