package com.taskmaster.controller;

import com.taskmaster.dto.AttachmentResponse;
import com.taskmaster.model.User;
import com.taskmaster.service.AttachmentService;
import java.nio.charset.StandardCharsets;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AttachmentController {
    private final AttachmentService attachments;

    @PostMapping(value = "/tasks/{taskId}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public AttachmentResponse upload(@AuthenticationPrincipal User me, @PathVariable Long taskId,
                                     @RequestParam("file") MultipartFile file) {
        return attachments.upload(taskId, me.getId(), file);
    }

    @GetMapping("/tasks/{taskId}/attachments")
    public List<AttachmentResponse> list(@AuthenticationPrincipal User me, @PathVariable Long taskId) {
        return attachments.list(taskId, me.getId());
    }

    /** Always served as a download (never rendered inline) so uploaded HTML/SVG cannot run in the API's origin. */
    @GetMapping("/attachments/{id}/download")
    public ResponseEntity<Resource> download(@AuthenticationPrincipal User me, @PathVariable Long id) {
        AttachmentService.Download d = attachments.download(id, me.getId());
        MediaType type = MediaType.APPLICATION_OCTET_STREAM;
        try {
            if (d.contentType() != null) type = MediaType.parseMediaType(d.contentType());
        } catch (Exception ignored) {
            // unknown/invalid stored content type: fall back to octet-stream
        }
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(d.fileName(), StandardCharsets.UTF_8).build().toString())
                .body(d.resource());
    }

    @DeleteMapping("/attachments/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User me, @PathVariable Long id) {
        attachments.delete(id, me.getId());
        return ResponseEntity.noContent().build();
    }
}
