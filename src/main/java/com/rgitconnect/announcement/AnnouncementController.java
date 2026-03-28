package com.rgitconnect.announcement;

import com.rgitconnect.common.CurrentUserService;
import com.rgitconnect.user.User;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/api/announcements")
public class AnnouncementController {

    private final AnnouncementRepository announcementRepository;
    private final CurrentUserService currentUserService;

    public AnnouncementController(AnnouncementRepository announcementRepository, CurrentUserService currentUserService) {
        this.announcementRepository = announcementRepository;
        this.currentUserService = currentUserService;
    }

    @PostMapping
    @ResponseBody
    public ResponseEntity<?> create(@RequestBody Map<String, String> payload) {
        String text = payload.get("announcement");
        if (text == null || text.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Announcement text required"));
        }
        User currentUser = currentUserService.getCurrentUserOrThrow();
        if (!currentUser.getIsAdmin()) {
            return ResponseEntity.status(403).body(Map.of("error", "Admin access required"));
        }
        Announcement a = new Announcement();
        a.setAdmin(currentUser);
        a.setAnnouncementText(text);
        announcementRepository.save(a);
        return ResponseEntity.ok(Map.of("message", "Announcement posted"));
    }

    @GetMapping
    @ResponseBody
    public ResponseEntity<List<Announcement>> list(@RequestParam(value = "limit", required = false, defaultValue = "20") int limit) {
        return ResponseEntity.ok(announcementRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, Math.max(1, Math.min(100, limit)))));
    }
}