package com.harrydev.ticket_management_backend.notification.service;

import com.harrydev.ticket_management_backend.common.exception.AppException;
import com.harrydev.ticket_management_backend.common.exception.ErrorCode;
import com.harrydev.ticket_management_backend.notification.dto.response.NotificationResponseDTO;
import com.harrydev.ticket_management_backend.notification.entity.Notification;
import com.harrydev.ticket_management_backend.notification.entity.NotificationType;
import com.harrydev.ticket_management_backend.notification.repository.NotificationRepository;
import com.harrydev.ticket_management_backend.user.entity.User;
import com.harrydev.ticket_management_backend.user.entity.UserStatus;
import com.harrydev.ticket_management_backend.user.repository.UserRepository;
import com.harrydev.ticket_management_backend.user.service.UserService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class NotificationService {

    NotificationRepository notificationRepository;
    UserRepository userRepository;
    UserService userService;
    EmailService emailService;
    Keycloak keycloak;

    @NonFinal
    @Value("${keycloak.realm}")
    String realm;

    @Transactional
    public void notifyUser(
            User recipient,
            NotificationType type,
            String title,
            String content,
            String refType,
            String refId,
            boolean sendEmail) {
        if (recipient == null) {
            return;
        }
        Notification notification = new Notification();
        notification.setUser(recipient);
        notification.setType(type);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setRefType(refType);
        notification.setRefId(refId);
        notification.setRead(false);
        notificationRepository.save(notification);

        if (sendEmail && recipient.getEmail() != null && !recipient.getEmail().isBlank()) {
            emailService.sendEmail(recipient.getEmail(), "[Eventra] " + title, content);
        }
    }

    @Transactional
    public void notifyRole(
            String roleName,
            NotificationType type,
            String title,
            String content,
            String refType,
            String refId,
            boolean sendEmail) {
        try {
            List<UserRepresentation> roleUsers = keycloak.realm(realm).roles().get(roleName).getUserMembers();
            if (roleUsers == null || roleUsers.isEmpty()) {
                return;
            }
            List<String> keycloakIds = roleUsers.stream().map(UserRepresentation::getId).toList();
            List<User> recipients = userRepository.findAllByKeycloakIdIn(keycloakIds).stream()
                    .filter(u -> u.getDeleteAt() == null && u.getStatus() == UserStatus.ACTIVE)
                    .toList();
            for (User recipient : recipients) {
                notifyUser(recipient, type, title, content, refType, refId, sendEmail);
            }
        } catch (Exception ex) {
            log.warn("Không thể gửi thông báo tới role {}: {}", roleName, ex.getMessage());
        }
    }

    @Transactional
    public List<NotificationResponseDTO> getMyNotifications(Jwt jwt) {
        User currentUser = findOrSyncUser(jwt);
        return notificationRepository.findAllByUser_IdOrderByCreatedAtDesc(currentUser.getId())
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public long getUnreadCount(Jwt jwt) {
        User currentUser = findOrSyncUser(jwt);
        return notificationRepository.countByUser_IdAndIsReadFalse(currentUser.getId());
    }

    @Transactional
    public NotificationResponseDTO markAsRead(UUID notificationId, Jwt jwt) {
        User currentUser = findOrSyncUser(jwt);
        Notification notification = notificationRepository.findByIdAndUser_Id(notificationId, currentUser.getId())
                .orElseThrow(() -> new AppException(ErrorCode.NOTIFICATION_NOT_FOUND));
        if (!notification.isRead()) {
            notification.setRead(true);
            notification = notificationRepository.save(notification);
        }
        return toDto(notification);
    }

    @Transactional
    public int markAllAsRead(Jwt jwt) {
        User currentUser = findOrSyncUser(jwt);
        return notificationRepository.markAllReadByUserId(currentUser.getId());
    }

    private User findOrSyncUser(Jwt jwt) {
        return userRepository.findByKeycloakId(jwt.getSubject())
                .orElseGet(() -> {
                    userService.syncCurrentUser(jwt);
                    return userRepository.findByKeycloakId(jwt.getSubject())
                            .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
                });
    }

    private NotificationResponseDTO toDto(Notification notification) {
        return NotificationResponseDTO.builder()
                .id(notification.getId())
                .type(notification.getType())
                .title(notification.getTitle())
                .content(notification.getContent())
                .refType(notification.getRefType())
                .refId(notification.getRefId())
                .read(notification.isRead())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}
