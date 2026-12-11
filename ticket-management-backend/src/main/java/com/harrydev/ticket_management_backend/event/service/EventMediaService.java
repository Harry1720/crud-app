package com.harrydev.ticket_management_backend.event.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.harrydev.ticket_management_backend.common.exception.AppException;
import com.harrydev.ticket_management_backend.common.exception.ErrorCode;
import com.harrydev.ticket_management_backend.event.dto.response.EventApprovalLogResponseDTO;
import com.harrydev.ticket_management_backend.event.dto.response.EventDocumentResponseDTO;
import com.harrydev.ticket_management_backend.event.dto.response.EventImageResponseDTO;
import com.harrydev.ticket_management_backend.event.dto.response.EventResponseDTO;
import com.harrydev.ticket_management_backend.event.entity.Event;
import com.harrydev.ticket_management_backend.event.entity.EventApprovalLog;
import com.harrydev.ticket_management_backend.event.entity.EventDocument;
import com.harrydev.ticket_management_backend.event.entity.EventDocumentType;
import com.harrydev.ticket_management_backend.event.entity.EventImage;
import com.harrydev.ticket_management_backend.event.entity.EventStatus;
import com.harrydev.ticket_management_backend.event.mapper.EventMapper;
import com.harrydev.ticket_management_backend.event.repository.EventApprovalLogRepository;
import com.harrydev.ticket_management_backend.event.repository.EventDocumentRepository;
import com.harrydev.ticket_management_backend.event.repository.EventImageRepository;
import com.harrydev.ticket_management_backend.event.repository.EventRepository;
import com.harrydev.ticket_management_backend.user.entity.User;
import com.harrydev.ticket_management_backend.user.repository.UserRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class EventMediaService {

    EventRepository eventRepository;
    EventImageRepository eventImageRepository;
    EventDocumentRepository eventDocumentRepository;
    EventApprovalLogRepository eventApprovalLogRepository;
    UserRepository userRepository;
    EventMapper eventMapper;
    Cloudinary cloudinary;

    @Transactional
    public EventResponseDTO uploadBanner(UUID eventId, MultipartFile file, String keycloakId) {
        User maker = findUser(keycloakId);
        Event event = eventRepository.findActiveByIdForUpdate(eventId)
                .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
        ensureOwner(event, maker);
        ensureEditable(event);

        validateImage(file);
        String oldPublicId = event.getBannerImagePublicId();
        UploadedAsset asset = uploadToCloudinary(
                file,
                "event_management/events/banners",
                "event-banner-" + eventId + "-" + UUID.randomUUID(),
                "image");

        event.setBannerImageUrl(asset.url());
        event.setBannerImagePublicId(asset.publicId());
        try {
            event = eventRepository.saveAndFlush(event);
        } catch (RuntimeException ex) {
            deleteFromCloudinary(asset.publicId(), "image");
            throw ex;
        }
        deleteAfterRollback(asset.publicId(), "image");
        if (oldPublicId != null && !oldPublicId.equals(asset.publicId())) {
            deleteAfterCommit(oldPublicId, "image");
        }
        return eventMapper.toEventResponse(event);
    }

    @Transactional(readOnly = true)
    public List<EventImageResponseDTO> getEventImages(UUID eventId) {
        ensureEventExists(eventId);
        return eventImageRepository.findAllByEvent_IdOrderBySortOrderAscIdAsc(eventId)
                .stream()
                .map(this::toImageDto)
                .toList();
    }

    @Transactional
    public EventImageResponseDTO addEventImage(UUID eventId, MultipartFile file, Integer sortOrder, String keycloakId) {
        User maker = findUser(keycloakId);
        Event event = eventRepository.findActiveByIdForUpdate(eventId)
                .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
        ensureOwner(event, maker);
        ensureEditable(event);

        validateImage(file);
        UploadedAsset asset = uploadToCloudinary(
                file,
                "event_management/events/gallery",
                "event-img-" + eventId + "-" + UUID.randomUUID(),
                "image");

        EventImage image = new EventImage();
        image.setEvent(event);
        image.setImageUrl(asset.url());
        image.setImagePublicId(asset.publicId());
        image.setSortOrder(sortOrder != null ? sortOrder : 0);

        try {
            image = eventImageRepository.saveAndFlush(image);
        } catch (RuntimeException ex) {
            deleteFromCloudinary(asset.publicId(), "image");
            throw ex;
        }
        deleteAfterRollback(asset.publicId(), "image");
        return toImageDto(image);
    }

    @Transactional
    public void deleteEventImage(UUID eventId, Long imageId, String keycloakId) {
        User maker = findUser(keycloakId);
        Event event = eventRepository.findActiveByIdForUpdate(eventId)
                .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
        ensureOwner(event, maker);
        ensureEditable(event);

        EventImage image = eventImageRepository.findByIdAndEvent_Id(imageId, eventId)
                .orElseThrow(() -> new AppException(ErrorCode.EVENT_MEDIA_NOT_FOUND));
        String publicId = image.getImagePublicId();
        eventImageRepository.delete(image);
        if (publicId != null && !publicId.isBlank()) {
            deleteAfterCommit(publicId, "image");
        }
    }

    @Transactional(readOnly = true)
    public List<EventDocumentResponseDTO> getEventDocuments(UUID eventId) {
        ensureEventExists(eventId);
        return eventDocumentRepository.findAllByEvent_IdOrderByCreatedAtDesc(eventId)
                .stream()
                .map(this::toDocDto)
                .toList();
    }

    @Transactional
    public EventDocumentResponseDTO addEventDocument(
            UUID eventId,
            MultipartFile file,
            EventDocumentType docType,
            String keycloakId) {
        User maker = findUser(keycloakId);
        Event event = eventRepository.findActiveByIdForUpdate(eventId)
                .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
        ensureOwner(event, maker);
        ensureEditable(event);

        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.EMPTY_DOCUMENT);
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new AppException(ErrorCode.OVER_SIZE_DOCUMENT);
        }

        UploadedAsset asset = uploadToCloudinary(
                file,
                "event_management/events/documents",
                "event-doc-" + eventId + "-" + UUID.randomUUID(),
                "auto");

        EventDocument document = new EventDocument();
        document.setEvent(event);
        document.setDocType(docType != null ? docType : EventDocumentType.PERMIT);
        document.setFileName(file.getOriginalFilename() != null ? file.getOriginalFilename() : "document");
        document.setFileUrl(asset.url());
        document.setFilePublicId(asset.publicId());
        document.setUploadedBy(maker);

        try {
            document = eventDocumentRepository.saveAndFlush(document);
        } catch (RuntimeException ex) {
            deleteFromCloudinary(asset.publicId(), "auto");
            throw ex;
        }
        deleteAfterRollback(asset.publicId(), "auto");
        return toDocDto(document);
    }

    @Transactional
    public void deleteEventDocument(UUID eventId, Long docId, String keycloakId) {
        User maker = findUser(keycloakId);
        Event event = eventRepository.findActiveByIdForUpdate(eventId)
                .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
        ensureOwner(event, maker);
        ensureEditable(event);

        EventDocument document = eventDocumentRepository.findByIdAndEvent_Id(docId, eventId)
                .orElseThrow(() -> new AppException(ErrorCode.EVENT_MEDIA_NOT_FOUND));
        String publicId = document.getFilePublicId();
        eventDocumentRepository.delete(document);
        if (publicId != null && !publicId.isBlank()) {
            deleteAfterCommit(publicId, "raw");
        }
    }

    @Transactional(readOnly = true)
    public List<EventApprovalLogResponseDTO> getApprovalLogs(UUID eventId) {
        ensureEventExists(eventId);
        return eventApprovalLogRepository.findAllByEvent_IdOrderByCreatedAtDesc(eventId)
                .stream()
                .map(this::toLogDto)
                .toList();
    }

    private void ensureEventExists(UUID eventId) {
        if (!eventRepository.existsById(eventId)) {
            throw new AppException(ErrorCode.EVENT_NOT_FOUND);
        }
    }

    private User findUser(String keycloakId) {
        return userRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }

    private void ensureOwner(Event event, User maker) {
        if (!event.getOrganizer().getId().equals(maker.getId())) {
            throw new AppException(ErrorCode.EVENT_NOT_FOUND);
        }
    }

    private void ensureEditable(Event event) {
        if (event.getStatus() != EventStatus.DRAFT && event.getStatus() != EventStatus.REJECTED) {
            throw new AppException(ErrorCode.EVENT_NOT_EDITABLE);
        }
    }

    private void validateImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.EMPTY_IMAGE);
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new AppException(ErrorCode.OVER_SIZE_IMAGE);
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new AppException(ErrorCode.NON_IMAGE);
        }
    }

    private UploadedAsset uploadToCloudinary(MultipartFile file, String folder, String publicId, String resourceType) {
        try {
            Map<?, ?> result = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "folder", folder,
                            "public_id", publicId,
                            "resource_type", resourceType));
            return new UploadedAsset((String) result.get("secure_url"), (String) result.get("public_id"));
        } catch (IOException ex) {
            throw new RuntimeException("Không đọc được file tải lên", ex);
        }
    }

    private void deleteFromCloudinary(String publicId, String resourceType) {
        if (publicId == null || publicId.isBlank()) {
            return;
        }
        try {
            cloudinary.uploader().destroy(publicId, ObjectUtils.asMap("resource_type", resourceType));
        } catch (Exception ex) {
            log.warn("Không xóa được tệp trên Cloudinary publicId={}: {}", publicId, ex.getMessage());
        }
    }

    private void deleteAfterRollback(String publicId, String resourceType) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    deleteFromCloudinary(publicId, resourceType);
                }
            }
        });
    }

    private void deleteAfterCommit(String publicId, String resourceType) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            deleteFromCloudinary(publicId, resourceType);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                deleteFromCloudinary(publicId, resourceType);
            }
        });
    }

    private EventImageResponseDTO toImageDto(EventImage image) {
        return EventImageResponseDTO.builder()
                .id(image.getId())
                .eventId(image.getEvent().getId())
                .imageUrl(image.getImageUrl())
                .sortOrder(image.getSortOrder())
                .createdAt(image.getCreatedAt())
                .build();
    }

    private EventDocumentResponseDTO toDocDto(EventDocument doc) {
        User uploader = doc.getUploadedBy();
        String uploaderName = uploader != null ? (uploader.getFirstName() + " " + uploader.getLastName()).trim() : "";
        return EventDocumentResponseDTO.builder()
                .id(doc.getId())
                .eventId(doc.getEvent().getId())
                .docType(doc.getDocType())
                .fileName(doc.getFileName())
                .fileUrl(doc.getFileUrl())
                .uploadedByName(uploaderName)
                .createdAt(doc.getCreatedAt())
                .build();
    }

    private EventApprovalLogResponseDTO toLogDto(EventApprovalLog logEntry) {
        User actor = logEntry.getActionBy();
        String actorName = actor != null ? (actor.getFirstName() + " " + actor.getLastName()).trim() : "";
        return EventApprovalLogResponseDTO.builder()
                .id(logEntry.getId())
                .eventId(logEntry.getEvent().getId())
                .action(logEntry.getAction())
                .actionById(actor != null ? actor.getId() : null)
                .actionByName(actorName)
                .actionByEmail(actor != null ? actor.getEmail() : null)
                .fromStatus(logEntry.getFromStatus())
                .toStatus(logEntry.getToStatus())
                .comment(logEntry.getComment())
                .createdAt(logEntry.getCreatedAt())
                .build();
    }

    private record UploadedAsset(String url, String publicId) {
    }
}
