package com.crimsonlogic.turfmanagementsystem.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.NotificationRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.NotificationResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Notification;
import com.crimsonlogic.turfmanagementsystem.entity.User;
import com.crimsonlogic.turfmanagementsystem.repository.NotificationRepository;
import com.crimsonlogic.turfmanagementsystem.repository.UserRepository;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.INotificationService;

@Service
public class NotificationServiceImpl
        implements INotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationServiceImpl(
            NotificationRepository notificationRepository,
            UserRepository userRepository) {

        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    // ============================================================
    // CREATE NOTIFICATION
    // ============================================================

    @Override
    @Transactional
    public NotificationResponseDTO createNotification(
            NotificationRequestDTO requestDTO) {

        User user = userRepository
                .findById(requestDTO.getUserId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User not found"));

        verifyNotificationCreateAccess(user.getUserId());

        Notification notification = new Notification();

        notification.setUser(user);
        notification.setTitle(requestDTO.getTitle());
        notification.setMessage(requestDTO.getMessage());
        notification.setType(requestDTO.getType());

        // New notifications are always unread
        notification.setIsRead(false);

        notification.setCreatedAt(LocalDateTime.now());

        Notification savedNotification =
                notificationRepository.save(notification);

        return mapToResponseDTO(savedNotification);
    }

    // ============================================================
    // GET ALL
    // ============================================================

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponseDTO>
            getAllNotifications() {

        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        if (!isAdmin) {
            throw new AccessDeniedException("Only administrators can access all notifications globally.");
        }

        return notificationRepository.findAll()
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    // ============================================================
    // GET BY ID
    // ============================================================

    @Override
    @Transactional(readOnly = true)
    public NotificationResponseDTO getNotificationById(
            String notificationId) {

        Notification notification =
                notificationRepository
                        .findById(notificationId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Notification not found"));

        verifyNotificationAccess(notification.getUser().getUserId());

        return mapToResponseDTO(notification);
    }

    // ============================================================
    // GET BY USER
    // ============================================================

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponseDTO>
            getNotificationsByUser(String userId) {

        if (!userRepository.existsById(userId)) {
            throw new IllegalArgumentException(
                    "User not found");
        }

        verifyNotificationAccess(userId);

        return notificationRepository
                .findByUserUserId(userId)
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    // ============================================================
    // GET UNREAD BY USER
    // ============================================================

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponseDTO>
            getUnreadNotificationsByUser(String userId) {

        if (!userRepository.existsById(userId)) {
            throw new IllegalArgumentException(
                    "User not found");
        }

        verifyNotificationAccess(userId);

        return notificationRepository
                .findByUserUserIdAndIsReadFalse(userId)
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    // ============================================================
    // MARK AS READ
    // ============================================================

    @Override
    @Transactional
    public NotificationResponseDTO markNotificationAsRead(
            String notificationId) {

        Notification notification =
                notificationRepository
                        .findById(notificationId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Notification not found"));

        verifyNotificationAccess(notification.getUser().getUserId());

        notification.setIsRead(true);

        Notification updatedNotification =
                notificationRepository.save(notification);

        return mapToResponseDTO(updatedNotification);
    }

    // ============================================================
    // MARK AS UNREAD
    // ============================================================

    @Override
    @Transactional
    public NotificationResponseDTO markNotificationAsUnread(
            String notificationId) {

        Notification notification =
                notificationRepository
                        .findById(notificationId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Notification not found"));

        verifyNotificationAccess(notification.getUser().getUserId());

        notification.setIsRead(false);

        Notification updatedNotification =
                notificationRepository.save(notification);

        return mapToResponseDTO(updatedNotification);
    }

    // ============================================================
    // UNREAD COUNT
    // ============================================================

    @Override
    @Transactional(readOnly = true)
    public long getUnreadNotificationCount(
            String userId) {

        if (!userRepository.existsById(userId)) {
            throw new IllegalArgumentException(
                    "User not found");
        }

        verifyNotificationAccess(userId);

        return notificationRepository
                .countByUserUserIdAndIsReadFalse(userId);
    }

    // ============================================================
    // MARK ALL AS READ
    // ============================================================

    @Override
    @Transactional
    public int markAllNotificationsAsRead(
            String userId) {

        if (!userRepository.existsById(userId)) {
            throw new IllegalArgumentException(
                    "User not found");
        }

        verifyNotificationAccess(userId);

        List<Notification> unreadNotifications =
                notificationRepository
                        .findByUserUserIdAndIsReadFalse(userId);

        if (unreadNotifications.isEmpty()) {
            return 0;
        }

        unreadNotifications.forEach(
                notification -> notification.setIsRead(true));

        notificationRepository.saveAll(unreadNotifications);

        return unreadNotifications.size();
    }

    // ============================================================
    // MAPPER
    // ============================================================

    private NotificationResponseDTO mapToResponseDTO(
            Notification notification) {

        NotificationResponseDTO responseDTO =
                new NotificationResponseDTO();

        responseDTO.setNotificationId(
                notification.getNotificationId());

        if (notification.getUser() != null) {
            responseDTO.setUserId(
                    notification.getUser().getUserId());
        }

        responseDTO.setTitle(
                notification.getTitle());

        responseDTO.setMessage(
                notification.getMessage());

        responseDTO.setType(
                notification.getType());

        responseDTO.setIsRead(
                notification.getIsRead());

        responseDTO.setCreatedAt(
                notification.getCreatedAt());

        return responseDTO;
    }

    private CustomUserDetails getAuthenticatedUserDetails() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails)) {
            throw new AccessDeniedException("Unable to verify user identity.");
        }
        return (CustomUserDetails) auth.getPrincipal();
    }

    private void verifyNotificationAccess(String userId) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return;
        }

        if (!userDetails.getUser().getUserId().equals(userId)) {
            throw new AccessDeniedException("You do not have permission to access these notifications.");
        }
    }

    private void verifyNotificationCreateAccess(String targetUserId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails)) {
            // Internal system calls or tests without security context can emit notifications
            return;
        }
        CustomUserDetails userDetails = (CustomUserDetails) auth.getPrincipal();
        boolean isStaffOrAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")
                        || a.getAuthority().equals("ROLE_OWNER")
                        || a.getAuthority().equals("ROLE_MANAGER")
                        || a.getAuthority().equals("ROLE_COACH"));
        if (isStaffOrAdmin) {
            return;
        }
        // Regular players can only create notifications for themselves (reject cross-user notification spoofing)
        if (!userDetails.getUser().getUserId().equals(targetUserId)) {
            throw new AccessDeniedException("You do not have permission to create notifications for other users.");
        }
    }
}