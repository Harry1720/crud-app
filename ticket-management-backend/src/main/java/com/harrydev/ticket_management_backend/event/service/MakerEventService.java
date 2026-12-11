package com.harrydev.ticket_management_backend.event.service;

import com.harrydev.ticket_management_backend.category.entity.Category;
import com.harrydev.ticket_management_backend.category.entity.CategoryStatus;
import com.harrydev.ticket_management_backend.category.repository.CategoryRepository;
import com.harrydev.ticket_management_backend.common.exception.AppException;
import com.harrydev.ticket_management_backend.common.exception.ErrorCode;
import com.harrydev.ticket_management_backend.event.dto.request.EventRequestDTO;
import com.harrydev.ticket_management_backend.event.dto.response.EventResponseDTO;
import com.harrydev.ticket_management_backend.event.entity.Event;
import com.harrydev.ticket_management_backend.event.entity.EventStatus;
import com.harrydev.ticket_management_backend.event.mapper.EventMapper;
import com.harrydev.ticket_management_backend.event.repository.EventRepository;
import com.harrydev.ticket_management_backend.event.workflow.EventApprovalWorkflowSupport;
import com.harrydev.ticket_management_backend.user.entity.User;
import com.harrydev.ticket_management_backend.user.repository.UserRepository;
import com.harrydev.ticket_management_backend.ticket.repository.TicketRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.camunda.bpm.engine.RuntimeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Xử lý các nghiệp vụ event thuộc quyền của Maker: tạo, quản lý, gửi duyệt và khôi phục. */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class MakerEventService {

    EventRepository eventRepository;
    EventMapper eventMapper;
    CategoryRepository categoryRepository;
    UserRepository userRepository;
    TicketRepository ticketRepository;
    RuntimeService runtimeService;

    /**
     * Tạo event mới ở trạng thái DRAFT.
     * Tìm tài khoản Maker và danh mục ACTIVE, chép dữ liệu request vào entity,
     * chuẩn hóa tiêu đề rồi lưu event cùng chủ sở hữu và danh mục.
     */
    @Transactional
    public EventResponseDTO createEvent(EventRequestDTO request, String keycloakId) {
        User organizer = findOrganizer(keycloakId);
        Category category = findActiveCategory(request.getCategoryId());

        Event event = new Event();
        eventMapper.applyRequestToEvent(request, event);
        event.setTitle(request.getTitle().trim());
        event.setCategory(category);
        event.setOrganizer(organizer);
        event.setStatus(EventStatus.DRAFT);
        return eventMapper.toEventResponse(eventRepository.save(event));
    }

    /**
     * Lấy toàn bộ event thuộc Maker hiện tại, gồm cả event đã xóa mềm.
     * Repository sắp xếp danh sách theo thời gian tạo mới nhất trước.
     */
    @Transactional(readOnly = true)
    public List<EventResponseDTO> getMyEvents(String keycloakId) {
        User organizer = findOrganizer(keycloakId);
        return eventRepository.findAllByOrganizer_IdOrderByCreatedAtDesc(organizer.getId())
                .stream().map(eventMapper::toEventResponse).toList();
    }

    /**
     * Lấy chi tiết event của Maker hiện tại, kể cả event đã xóa mềm.
     * Nếu event không tồn tại hoặc thuộc về Maker khác thì báo EVENT_NOT_FOUND.
     */
    @Transactional(readOnly = true)
    public EventResponseDTO getMyEvent(UUID id, String keycloakId) {
        User organizer = findOrganizer(keycloakId);
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
        ensureOwner(event, organizer);
        return eventMapper.toEventResponse(event);
    }

    /**
     * Cập nhật event chưa bị xóa của Maker hiện tại.
     * Chỉ cho phép trạng thái DRAFT hoặc REJECTED; event REJECTED sau khi sửa sẽ về DRAFT.
     * Danh mục mới phải ACTIVE và tiêu đề được trim trước khi lưu.
     */
    @Transactional
    public EventResponseDTO updateEvent(UUID id, EventRequestDTO request, String keycloakId) {
        User organizer = findOrganizer(keycloakId);
        Event event = eventRepository.findActiveByIdForUpdate(id)
                .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
        ensureOwner(event, organizer);
        ensureStatus(event, EventStatus.DRAFT, EventStatus.REJECTED, EventStatus.PUBLISHED);
        if (event.getStatus() == EventStatus.PUBLISHED
                && event.getStartDatetime() != null
                && !event.getStartDatetime().isAfter(OffsetDateTime.now())) {
            throw new AppException(ErrorCode.EVENT_NOT_EDITABLE);
        }
        Integer requestedCapacity = request.getCapacity();
        if (requestedCapacity != null
                && ticketRepository.sumAllocatedCapacityByEventId(event.getId()) > requestedCapacity) {
            throw new AppException(ErrorCode.EVENT_TICKET_CAPACITY_EXCEEDED);
        }
        boolean needsReapproval = event.getStatus() == EventStatus.REJECTED
                || event.getStatus() == EventStatus.PUBLISHED;
        String previousBannerUrl = event.getBannerImageUrl();

        eventMapper.applyRequestToEvent(request, event);
        if (request.getBannerImageUrl() == null || request.getBannerImageUrl().isBlank()) {
            event.setBannerImageUrl(previousBannerUrl);
        }
        event.setTitle(request.getTitle().trim());
        event.setCategory(findActiveCategory(request.getCategoryId()));
        if (needsReapproval) {
            event.setStatus(EventStatus.DRAFT);
        }
        return eventMapper.toEventResponse(eventRepository.save(event));
    }

    /**
     * Khởi chạy quy trình Camunda {@code event_approval_process} cho event DRAFT.
     * Delegate sẽ chuyển trạng thái sang PENDING_APPROVAL, lưu processInstanceId và ghi log SUBMIT.
     */
    @Transactional
    public EventResponseDTO submitEvent(UUID id, String keycloakId) {
        User organizer = findOrganizer(keycloakId);
        Event event = findActiveEvent(id);
        ensureOwner(event, organizer);
        ensureStatus(event, EventStatus.DRAFT);

        runtimeService.startProcessInstanceByKey(
                EventApprovalWorkflowSupport.PROCESS_KEY,
                event.getId().toString(),
                Map.of(
                        "eventId", event.getId().toString(),
                        "organizerId", organizer.getId().toString()));

        return eventMapper.toEventResponse(findActiveEvent(id));
    }

    /**
     * Xóa mềm event của chủ sở hữu bằng cách đặt deletedAt thành thời điểm hiện tại.
     * Chỉ event chưa xóa và đang ở trạng thái DRAFT mới được xóa.
     */
    @Transactional
    public void deleteEvent(UUID id, String keycloakId) {
        User organizer = findOrganizer(keycloakId);
        Event event = findActiveEvent(id);
        ensureOwner(event, organizer);
        ensureStatus(event, EventStatus.DRAFT);
        event.setDeletedAt(OffsetDateTime.now());
        eventRepository.save(event);
    }

    /**
     * Khôi phục event đã xóa mềm của chủ sở hữu bằng cách đặt deletedAt về null.
     * Nếu event không tồn tại trong nhóm đã xóa hoặc thuộc người khác thì báo không tìm thấy.
     */
    @Transactional
    public EventResponseDTO restoreEvent(UUID id, String keycloakId) {
        User organizer = findOrganizer(keycloakId);
        Event event = eventRepository.findByIdAndDeletedAtIsNotNull(id)
                .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
        ensureOwner(event, organizer);
        event.setDeletedAt(null);
        return eventMapper.toEventResponse(eventRepository.save(event));
    }

    /** Tra cứu bản ghi User theo subject (Keycloak ID) từ JWT; báo USER_NOT_FOUND nếu chưa đồng bộ. */
    private User findOrganizer(String keycloakId) {
        return userRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }

    /** Tìm danh mục theo ID và từ chối dùng danh mục không ở trạng thái ACTIVE. */
    private Category findActiveCategory(Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new AppException(ErrorCode.CATEGORY_NOT_FOUND));
        if (category.getDeletedAt() != null) {
            throw new AppException(ErrorCode.CATEGORY_NOT_FOUND);
        }
        if (category.getStatus() != CategoryStatus.ACTIVE) {
            throw new AppException(ErrorCode.CATEGORY_INACTIVE);
        }
        return category;
    }

    /** Tìm event chưa bị xóa mềm; không tìm thấy thì ném lỗi EVENT_NOT_FOUND. */
    private Event findActiveEvent(UUID id) {
        return eventRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
    }

    /** Đảm bảo Maker hiện tại là người sở hữu event; dùng lỗi không tìm thấy để không lộ quyền sở hữu. */
    private void ensureOwner(Event event, User organizer) {
        if (!event.getOrganizer().getId().equals(organizer.getId())) {
            throw new AppException(ErrorCode.EVENT_NOT_FOUND);
        }
    }

    /** Kiểm tra trạng thái event có thuộc danh sách trạng thái được phép của nghiệp vụ không. */
    private void ensureStatus(Event event, EventStatus... allowedStatuses) {
        if (!List.of(allowedStatuses).contains(event.getStatus())) {
            throw new AppException(ErrorCode.EVENT_NOT_EDITABLE);
        }
    }
}
