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
import com.harrydev.ticket_management_backend.user.entity.User;
import com.harrydev.ticket_management_backend.user.repository.UserRepository;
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
   UserRepository userRepository;

   @Transactional(readOnly = true)
   public List<TicketResponseDTO> getMakerEventTickets(UUID eventId, String keycloakId) {
      Event event = eventRepository.findById(eventId)
            .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
      User maker = userRepository.findByKeycloakId(keycloakId)
            .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
      if (!event.getOrganizer().getId().equals(maker.getId())) {
         throw new AppException(ErrorCode.EVENT_NOT_FOUND);
      }
      return ticketMapper.toListTicket(ticketRepository.findAllByEvent_Id(event.getId()));
   }

   @Transactional
   public TicketResponseDTO createMakerTicket(UUID eventId, TicketRequestDTO request, String keycloakId) {
      Event event = findEditableEventForMaker(eventId, keycloakId);
      return createTicket(event, request);
   }

   @Transactional
   public TicketResponseDTO updateMakerTicket(UUID eventId, UUID ticketId, TicketRequestDTO request, String keycloakId) {
      Event event = findEditableEventForMaker(eventId, keycloakId);
      Ticket ticket = ticketRepository.findActiveByIdForUpdate(ticketId)
            .filter(item -> item.getEvent().getId().equals(event.getId()))
            .orElseThrow(() -> new AppException(ErrorCode.TICKET_NOT_FOUND));
      return updateTicket(ticket, request);
   }

   @Transactional
   public TicketResponseDTO deleteMakerTicket(UUID eventId, UUID ticketId, String keycloakId) {
      Event event = findEditableEventForMaker(eventId, keycloakId);
      Ticket ticket = ticketRepository.findById(ticketId)
            .filter(item -> item.getEvent().getId().equals(event.getId()))
            .orElseThrow(() -> new AppException(ErrorCode.TICKET_NOT_FOUND));
      ensureNotDeleted(ticket);
      ticket.setDeletedAt(OffsetDateTime.now());
      return ticketMapper.toTicket(ticketRepository.save(ticket));
   }

   private Event findEditableEventForMaker(UUID eventId, String keycloakId) {
      Event event = eventRepository.findActiveByIdForUpdate(eventId)
            .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
      User maker = userRepository.findByKeycloakId(keycloakId)
            .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
      if (!event.getOrganizer().getId().equals(maker.getId())) {
         throw new AppException(ErrorCode.EVENT_NOT_FOUND);
      }
      if (event.getStatus() != EventStatus.DRAFT && event.getStatus() != EventStatus.REJECTED) {
         throw new AppException(ErrorCode.EVENT_NOT_EDITABLE);
      }
      return event;
   }

   private TicketResponseDTO createTicket(Event event, TicketRequestDTO request) {
      String ticketName = request.getTicketName().trim();
      if (ticketRepository.existsByEvent_IdAndTicketNameIgnoreCase(event.getId(), ticketName)) {
         throw new AppException(ErrorCode.TICKET_NAME_EXISTED);
      }
      ensureCapacity(event, request.getQuantityTotal());
      Ticket ticket = new Ticket();
      ticketMapper.applyRequestToTicket(request, ticket);
      ticket.setEvent(event);
      ticket.setTicketName(ticketName);
      return ticketMapper.toTicket(ticketRepository.save(ticket));
   }

   private TicketResponseDTO updateTicket(Ticket ticket, TicketRequestDTO request) {
      Event event = eventRepository.findActiveByIdForUpdate(ticket.getEvent().getId())
            .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
      String ticketName = request.getTicketName().trim();
      if (ticketRepository.existsByEvent_IdAndTicketNameIgnoreCaseAndIdNot(event.getId(), ticketName, ticket.getId())) {
         throw new AppException(ErrorCode.TICKET_NAME_EXISTED);
      }
      if (request.getQuantityTotal() < (long) ticket.getQuantitySold() + ticket.getQuantityHeld()) {
         throw new AppException(ErrorCode.INVALID_TICKET_INVENTORY);
      }
      ensureCapacity(event, (long) request.getQuantityTotal() - ticket.getQuantityTotal());
      ticketMapper.applyRequestToTicket(request, ticket);
      ticket.setTicketName(ticketName);
      return ticketMapper.toTicket(ticketRepository.save(ticket));
   }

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
      return createTicket(event, request);
   }

   @Transactional
   public TicketResponseDTO updateTicket(UUID ticketId, TicketRequestDTO request) {
      Ticket ticket = ticketRepository.findActiveByIdForUpdate(ticketId)
            .orElseThrow(() -> new AppException(ErrorCode.TICKET_NOT_FOUND));
      return updateTicket(ticket, request);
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
