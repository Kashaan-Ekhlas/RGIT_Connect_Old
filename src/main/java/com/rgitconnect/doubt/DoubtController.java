package com.rgitconnect.doubt;

import com.rgitconnect.common.CurrentUserService;
import com.rgitconnect.user.User;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/api/doubts")
public class DoubtController {

    private final DoubtRepository doubtRepository;
    private final DoubtReplyRepository doubtReplyRepository;
    private final CurrentUserService currentUserService;

    public DoubtController(DoubtRepository doubtRepository, DoubtReplyRepository doubtReplyRepository, CurrentUserService currentUserService) {
        this.doubtRepository = doubtRepository;
        this.doubtReplyRepository = doubtReplyRepository;
        this.currentUserService = currentUserService;
    }

    @PostMapping
    @ResponseBody
    public ResponseEntity<?> post(@RequestBody Map<String, String> payload) {
        String text = payload.get("doubt");
        if (text == null || text.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Doubt text required"));
        }

        User user = currentUserService.getCurrentUserOrThrow();
        Doubt doubt = new Doubt();
        doubt.setUser(user);
        doubt.setDoubtText(text.trim());
        doubtRepository.save(doubt);
        return ResponseEntity.ok(Map.of("message", "Doubt posted"));
    }

    @GetMapping
    @ResponseBody
    public ResponseEntity<List<Doubt>> list() {
        return ResponseEntity.ok(doubtRepository.findAllByOrderByCreatedAtDesc());
    }

    @PostMapping("/{id}/respond")
    @ResponseBody
    public ResponseEntity<?> respond(@PathVariable("id") Integer id, @RequestBody Map<String, String> payload) {
        String response = payload.get("response");
        if (response == null || response.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Reply text required"));
        }

        Doubt doubt = doubtRepository.findById(id).orElse(null);
        if (doubt == null) {
            return ResponseEntity.notFound().build();
        }
        if (Boolean.TRUE.equals(doubt.getClosed())) {
            return ResponseEntity.badRequest().body(Map.of("error", "This doubt is already closed"));
        }

        User currentUser = currentUserService.getCurrentUserOrThrow();
        DoubtReply reply = new DoubtReply();
        reply.setDoubt(doubt);
        reply.setUser(currentUser);
        reply.setReplyText(response.trim());
        doubtReplyRepository.save(reply);

        return ResponseEntity.ok(Map.of("message", "Reply posted"));
    }

    @PostMapping("/{id}/close")
    @ResponseBody
    public ResponseEntity<?> close(@PathVariable("id") Integer id, @RequestBody Map<String, String> payload) {
        String reason = payload.get("reason");
        if (reason == null || reason.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Close reason required"));
        }

        Doubt doubt = doubtRepository.findById(id).orElse(null);
        if (doubt == null) {
            return ResponseEntity.notFound().build();
        }
        if (Boolean.TRUE.equals(doubt.getClosed())) {
            return ResponseEntity.badRequest().body(Map.of("error", "This doubt is already closed"));
        }

        User currentUser = currentUserService.getCurrentUserOrThrow();
        boolean isOwner = doubt.getUser() != null && doubt.getUser().getId().equals(currentUser.getId());
        boolean isAdmin = Boolean.TRUE.equals(currentUser.getIsAdmin());
        if (!isOwner && !isAdmin) {
            return ResponseEntity.status(403).body(Map.of("error", "Only the original poster or an admin can close this doubt"));
        }

        doubt.setClosed(true);
        doubt.setCloseReason(reason.trim());
        doubt.setClosedBy(currentUser);
        doubt.setClosedAt(Instant.now());
        doubtRepository.save(doubt);
        return ResponseEntity.ok(Map.of("message", "Doubt closed"));
    }
}
