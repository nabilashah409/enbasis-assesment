package com.example.app.service;

import com.example.app.dto.NotificationResponse;
import com.example.app.entity.Notification;
import com.example.app.entity.User;
import com.example.app.repository.NotificationRepository;
import com.example.app.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;

    public NotificationService(NotificationRepository notificationRepository,
                               UserRepository userRepository,
                               CurrentUserService currentUserService) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public void create(Long userId, String type, String title, String body) {
        User target = userRepository.getReferenceById(userId);
        Notification n = new Notification();
        n.setUser(target);
        n.setType(type);
        n.setTitle(title);
        n.setBody(body);
        notificationRepository.save(n);
    }

    @Transactional
    public void createForCurrentUser(String type, String title, String body) {
        User user = currentUserService.getCurrentUser();
        Notification n = new Notification();
        n.setUser(user);
        n.setType(type);
        n.setTitle(title);
        n.setBody(body);
        notificationRepository.save(n);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listForCurrentUser(int limit) {
        User user = currentUserService.getCurrentUser();
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId(), PageRequest.of(0, Math.min(limit, 100)))
                .stream()
                .map(NotificationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount() {
        User user = currentUserService.getCurrentUser();
        return notificationRepository.countByUserIdAndReadAtIsNull(user.getId());
    }

    @Transactional
    public void markRead(Long id) {
        User user = currentUserService.getCurrentUser();
        Notification n = notificationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        if (!n.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your notification");
        }
        n.setReadAt(Instant.now());
        notificationRepository.save(n);
    }

    @Transactional
    public void markAllRead() {
        User user = currentUserService.getCurrentUser();
        List<Notification> unread = notificationRepository.findByUserIdAndReadAtIsNull(user.getId());
        Instant now = Instant.now();
        for (Notification n : unread) {
            n.setReadAt(now);
            notificationRepository.save(n);
        }
    }
}
