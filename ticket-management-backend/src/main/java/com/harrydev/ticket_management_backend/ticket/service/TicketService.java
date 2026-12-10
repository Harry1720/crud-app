package com.harrydev.ticket_management_backend.ticket.service;

import com.harrydev.ticket_management_backend.common.exception.AppException;
import com.harrydev.ticket_management_backend.common.exception.ErrorCode;
import com.harrydev.ticket_management_backend.event.entity.Event;
import com.harrydev.ticket_management_backend.event.entity.EventStatus;
import com.harrydev.ticket_management_backend.event.repository.EventRepository;
import com.harrydev.ticket_management_backend.ticket.dto.request.TicketRequestDTO;
import com.harrydev.ticket_management_backend.ticket.dto.request.TicketStatusRequestDTO;
import com.harrydev.ticket_management_backend.ticket.dto.response.TicketResponseDTO;
import com.harrydev.ticket_management_backend.ticket.entity.Ticket;
import com.harrydev.ticket_management_backend.ticket.entity.TicketStatus;
import com.harrydev.ticket_management_backend.ticket.mapper.TicketMapper;
import com.harrydev.ticket_management_backend.ticket.repository.TicketRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)

@Service
public class TicketService {

   EventRepository eventRepository;
   TicketRepository ticketRepository;
   TicketMapper ticketMapper;

   @Transactional(readOnly = true)
   public List<TicketResponseDTO> getCustomerEventTickets(UUID eventId) {
      eventRepository.findByIdAndStatusAndDeletedAtIsNull(eventId, EventStatus.PUBLISHED)
            .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));

      List<Ticket> ticket = ticketRepository.findAllByEvent_IdAndStatusAndDeletedAtIsNull(
            eventId, TicketStatus.ACTIVE);
      return ticketMapper.toListTicket(ticket);
   }

   @Transactional(readOnly = true)
   public List<TicketResponseDTO> getStaffEventTickets(UUID eventId) {
      List<Ticket> ticket = ticketRepository.findAllByEvent_Id(eventId);
      return ticketMapper.toListTicket(ticket);
   }

   @Transactional(readOnly = true)
   public TicketResponseDTO getCustomerTicketDetail(UUID ticketId) {
      Ticket ticket = ticketRepository.findByIdAndStatusAndDeletedAtIsNull(ticketId, TicketStatus.ACTIVE)
            .orElseThrow(() -> new AppException(ErrorCode.TICKET_NOT_FOUND));
      ensurePublishedEvent(ticket.getEvent());
      return ticketMapper.toTicket(ticket);
   }

   @Transactional(readOnly = true)
   public TicketResponseDTO getStaffTicketDetail(UUID ticketId) {
      return ticketMapper.toTicket(
            ticketRepository.findById(ticketId)
                  .orElseThrow(() -> new AppException(ErrorCode.TICKET_NOT_FOUND)));
   }

   @Transactional
   public TicketResponseDTO createTicket(UUID eventId, TicketRequestDTO request) {
      Event event = eventRepository.findActiveByIdForUpdate(eventId)
            .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
      String ticketName = request.getTicketName().trim();
      if (ticketRepository.existsByEvent_IdAndTicketNameIgnoreCase(eventId, ticketName)) {
         throw new AppException(ErrorCode.TICKET_NAME_EXISTED);
      }
      ensureCapacity(event, request.getQuantityTotal());

      Ticket ticket = new Ticket();
      ticketMapper.applyRequestToTicket(request, ticket);
      ticket.setEvent(event); //Phải lưu cả object event vào ticket để lưu khóa ngoại
      ticket.setTicketName(ticketName);

      return ticketMapper.toTicket(ticketRepository.save(ticket));
   }

   @Transactional
   public TicketResponseDTO updateTicket(UUID ticketId, TicketRequestDTO request) {
      Ticket ticket = ticketRepository.findActiveByIdForUpdate(ticketId)
            .orElseThrow(() -> new AppException(ErrorCode.TICKET_NOT_FOUND));
      Event event = eventRepository.findActiveByIdForUpdate(ticket.getEvent().getId())
            .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));

      String ticketName = request.getTicketName().trim();

      if (ticketRepository.existsByEvent_IdAndTicketNameIgnoreCaseAndIdNot(
            ticket.getEvent().getId(), ticketName, ticketId)) {
         throw new AppException(ErrorCode.TICKET_NAME_EXISTED);
      }
      if (request.getQuantityTotal() < (long) ticket.getQuantitySold() + ticket.getQuantityHeld()) {
         throw new AppException(ErrorCode.INVALID_TICKET_INVENTORY);
      }
      ensureCapacity(event, (long) request.getQuantityTotal() - ticket.getQuantityTotal());
      // existsByNameIgnoreCaseAndIdNot kiểm tra xem có bản ghi nào có cùng tên (không
      // phân biệt chữ hoa/chữ thường) nhưng có ID khác với ID được truyền vào hay
      // không.

      ticketMapper.applyRequestToTicket(request, ticket);
      ticket.setTicketName(ticketName);
      // setName(name) gán tên đã được trim(). Mapper có thể đã chép tên từ request,
      // nhưng tên đó chưa chắc đã được loại bỏ khoảng trắng đầu/cuối.
      return ticketMapper.toTicket(ticketRepository.save(ticket));
   }

   @Transactional
   public TicketResponseDTO updateTicketStatus(UUID ticketId, TicketStatus status) {
      Ticket ticket = findTicket(ticketId);
      ensureNotDeleted(ticket);
      ticket.setStatus(status);
      return ticketMapper.toTicket(ticketRepository.save(ticket));
   }

   @Transactional
   public TicketResponseDTO deleteTicket(UUID ticketId) {
      Ticket ticket = findTicket(ticketId);
      ensureNotDeleted(ticket);
      ticket.setDeletedAt(OffsetDateTime.now());
      return ticketMapper.toTicket(ticketRepository.save(ticket));
   }

   @Transactional
   public TicketResponseDTO restoreTicket(UUID ticketId) {
      Ticket ticket = ticketRepository.findDeletedByIdForUpdate(ticketId)
            .orElseThrow(() -> new AppException(ErrorCode.TICKET_NOT_FOUND));
      Event event = eventRepository.findActiveByIdForUpdate(ticket.getEvent().getId())
            .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
      ensureCapacity(event, (long) ticket.getQuantityTotal() - ticket.getQuantitySold() - ticket.getQuantityHeld());
      ticket.setDeletedAt(null);
      return ticketMapper.toTicket(ticketRepository.save(ticket));
   }

   private Ticket findTicket(UUID ticketId) {
      return ticketRepository.findById(ticketId).orElseThrow(() -> new AppException(ErrorCode.TICKET_NOT_FOUND));
   }

   private void ensureNotDeleted(Ticket ticket) {
      if (ticket.getDeletedAt() != null) {
         throw new AppException(ErrorCode.TICKET_NOT_FOUND);
      }
   }

   private void ensurePublishedEvent(Event event) {
      if (event.getStatus() != EventStatus.PUBLISHED || event.getDeletedAt() != null) {
         throw new AppException(ErrorCode.TICKET_NOT_FOUND);
      }
   }

   private void ensureCapacity(Event event, long quantityChange) {
      Integer eventCapacity = event.getCapacity();
      if (eventCapacity == null || eventCapacity <= 0) {
         throw new AppException(ErrorCode.INVALID_EVENT_CAPACITY);
      }

      long allocatedCapacity = ticketRepository.sumAllocatedCapacityByEventId(event.getId());
      if (allocatedCapacity + quantityChange > eventCapacity) {
         throw new AppException(ErrorCode.EVENT_TICKET_CAPACITY_EXCEEDED);
      }
   }
}
