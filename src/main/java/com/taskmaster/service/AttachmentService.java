package com.taskmaster.service;

import com.taskmaster.config.AppProperties;
import com.taskmaster.dto.AttachmentResponse;
import com.taskmaster.exception.ApiException;
import com.taskmaster.model.Attachment;
import com.taskmaster.model.Task;
import com.taskmaster.model.User;
import com.taskmaster.repository.AttachmentRepository;
import com.taskmaster.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Stores uploaded files on local disk under random names; metadata lives in the database. */
@Service
public class AttachmentService {
    private static final Logger log = LoggerFactory.getLogger(AttachmentService.class);

    private final AttachmentRepository attachments;
    private final UserRepository users;
    private final TaskAccess access;
    private final NotificationService notifications;
    private final Mapper mapper;
    private final Path root;

    public AttachmentService(AttachmentRepository attachments, UserRepository users, TaskAccess access,
                             NotificationService notifications, Mapper mapper, AppProperties props) {
        this.attachments = attachments;
        this.users = users;
        this.access = access;
        this.notifications = notifications;
        this.mapper = mapper;
        this.root = Paths.get(props.uploadDir()).toAbsolutePath().normalize();
    }

    @PostConstruct
    void init() throws IOException {
        Files.createDirectories(root);
    }

    /** A downloadable file plus its metadata. */
    public record Download(Resource resource, String fileName, String contentType) {}

    @Transactional
    public AttachmentResponse upload(Long taskId, Long userId, MultipartFile file) {
        Task task = access.require(taskId, userId);
        if (file == null || file.isEmpty()) throw ApiException.badRequest("File is empty");
        User uploader = users.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));

        String storedName = UUID.randomUUID().toString();
        Path target = root.resolve(storedName).normalize();
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not store file", e);
        }
        try {
            Attachment a = new Attachment();
            a.setTask(task);
            a.setUploader(uploader);
            a.setFileName(safeFileName(file.getOriginalFilename()));
            a.setContentType(file.getContentType());
            a.setSize(file.getSize());
            a.setStoredName(storedName);
            attachments.save(a);
            TaskNotifier.notifyParticipants(notifications, task, uploader, "ATTACHMENT_ADDED", "attached a file to");
            return mapper.attachment(a);
        } catch (RuntimeException e) {
            deleteQuietly(target);   // do not leave an orphan file behind if the DB write fails
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public List<AttachmentResponse> list(Long taskId, Long userId) {
        access.require(taskId, userId);
        return attachments.findByTaskIdOrderByCreatedAtAsc(taskId).stream().map(mapper::attachment).toList();
    }

    @Transactional(readOnly = true)
    public Download download(Long attachmentId, Long userId) {
        Attachment a = load(attachmentId, userId);
        Path path = root.resolve(a.getStoredName()).normalize();
        if (!path.startsWith(root) || !Files.isReadable(path)) {
            throw ApiException.notFound("Attachment file is missing");
        }
        return new Download(new PathResource(path), a.getFileName(), a.getContentType());
    }

    /** The uploader or the person allowed to delete the task may remove an attachment. */
    @Transactional
    public void delete(Long attachmentId, Long userId) {
        Attachment a = load(attachmentId, userId);
        if (!a.getUploader().getId().equals(userId) && !access.canDelete(a.getTask(), userId)) {
            throw ApiException.forbidden("Only the uploader or task owner can delete this attachment");
        }
        deleteQuietly(root.resolve(a.getStoredName()).normalize());
        attachments.delete(a);
    }

    /** Called when the parent task is deleted. */
    @Transactional
    public void deleteAllForTask(Task task) {
        List<Attachment> all = attachments.findByTaskIdOrderByCreatedAtAsc(task.getId());
        all.forEach(a -> deleteQuietly(root.resolve(a.getStoredName()).normalize()));
        attachments.deleteAll(all);
    }

    private Attachment load(Long attachmentId, Long userId) {
        Attachment a = attachments.findById(attachmentId)
                .orElseThrow(() -> ApiException.notFound("Attachment not found"));
        access.require(a.getTask().getId(), userId);
        return a;
    }

    /** Strips any directory part and control characters from the client-supplied name. */
    static String safeFileName(String original) {
        if (original == null || original.isBlank()) return "file";
        String name = original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}]", "").trim();
        if (name.isEmpty() || name.equals("..") || name.equals(".")) return "file";
        return name.length() > 200 ? name.substring(name.length() - 200) : name;
    }

    private void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("Could not delete {}", path, e);
        }
    }
}
