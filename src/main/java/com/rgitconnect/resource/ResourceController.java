package com.rgitconnect.resource;

import com.rgitconnect.common.CurrentUserService;
import com.rgitconnect.user.User;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/api/resources")
public class ResourceController {

    private final ResourceRepository resourceRepository;
    private final CurrentUserService currentUserService;

    private final Path uploadDir;

    public ResourceController(ResourceRepository resourceRepository, CurrentUserService currentUserService,
                              @org.springframework.beans.factory.annotation.Value("${app.storage.upload-dir:uploads}") String uploadDir) throws IOException {
        this.resourceRepository = resourceRepository;
        this.currentUserService = currentUserService;
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(this.uploadDir);
    }

    public static class ResourceResponse {
        public Integer id;
        public String topic;
        public String semester;
        public String subject;
        public String filename;
        public String uploaderUsername;
        public java.time.Instant createdAt;

        public static ResourceResponse fromEntity(ResourceEntity e) {
            ResourceResponse r = new ResourceResponse();
            r.id = e.getId();
            r.topic = e.getTopic();
            r.semester = e.getSemester();
            r.subject = e.getSubject();
            r.filename = e.getFilename();
            r.createdAt = e.getCreatedAt();
            r.uploaderUsername = e.getUploader() != null ? e.getUploader().getUsername() : null;
            return r;
        }
    }

    @PostMapping(value = "/upload")
    @ResponseBody
    public ResponseEntity<?> upload(@RequestParam("file") MultipartFile file,
                                    @RequestParam("topic") String topic,
                                    @RequestParam("semester") String semester,
                                    @RequestParam("subject") String subject) throws IOException {
        if (file.isEmpty() || !StringUtils.hasText(topic) || !StringUtils.hasText(semester) || !StringUtils.hasText(subject)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Missing fields"));
        }
        String original = file.getOriginalFilename();
        String safe = System.currentTimeMillis() + "_" + (original == null ? "file" : original.replaceAll("[^a-zA-Z0-9_.-]", "_"));
        Path dest = uploadDir.resolve(safe);
        Files.copy(file.getInputStream(), dest);

        User user = currentUserService.getCurrentUserOrThrow();
        ResourceEntity r = new ResourceEntity();
        r.setUploader(user);
        r.setTopic(topic);
        r.setSemester(semester);
        r.setSubject(subject);
        r.setFilename(safe);
        r.setApproved(false);
        resourceRepository.save(r);
        return ResponseEntity.ok(Map.of("message", "Uploaded. Pending admin approval."));
    }

    @GetMapping("/search")
    @ResponseBody
    public ResponseEntity<List<ResourceResponse>> search(@RequestParam(value = "q", required = false) String topic,
                                                         @RequestParam(value = "semester", required = false) String semester,
                                                         @RequestParam(value = "subject", required = false) String subject) {
        List<ResourceEntity> list = resourceRepository.searchApproved(topic, semester, subject);
        return ResponseEntity.ok(list.stream().map(ResourceResponse::fromEntity).toList());
    }

    @PostMapping("/approve/{id}")
    @ResponseBody
    public ResponseEntity<?> approve(@PathVariable("id") Integer id) {
        ResourceEntity r = resourceRepository.findById(id).orElse(null);
        if (r == null) return ResponseEntity.notFound().build();
        r.setApproved(true);
        resourceRepository.save(r);
        return ResponseEntity.ok(Map.of("message", "Approved"));
    }

    @GetMapping("/download/{id}")
    @ResponseBody
    public ResponseEntity<?> download(@PathVariable("id") Integer id) throws IOException {
        ResourceEntity r = resourceRepository.findById(id).orElse(null);
        if (r == null) {
            return ResponseEntity.status(404).body(Map.of("error", "Resource not found"));
        }
        if (!Boolean.TRUE.equals(r.getApproved())) {
            return ResponseEntity.status(403).body(Map.of("error", "Resource not approved"));
        }

        Path filePath = uploadDir.resolve(r.getFilename()).normalize();
        if (!Files.exists(filePath)) {
            return ResponseEntity.status(404).body(Map.of("error", "File not found on server"));
        }

        Resource fileResource = new PathResource(filePath);
        String downloadName = r.getFilename();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + downloadName + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(fileResource);
    }

    @GetMapping("/approved")
    @ResponseBody
    public ResponseEntity<List<ResourceResponse>> listApproved() {
        List<ResourceEntity> list = resourceRepository.searchApproved(null, null, null);
        return ResponseEntity.ok(list.stream().map(ResourceResponse::fromEntity).toList());
    }
}