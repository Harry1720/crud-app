package com.harrydev.ticket_management_backend.booking.mapper;

import com.harrydev.ticket_management_backend.booking.dto.response.BookingItemResponseDTO;
import com.harrydev.ticket_management_backend.booking.dto.response.BookingResponseDTO;
import com.harrydev.ticket_management_backend.booking.dto.response.IssuedTicketResponseDTO;
import com.harrydev.ticket_management_backend.booking.entity.Booking;
import com.harrydev.ticket_management_backend.booking.entity.BookingItem;
import com.harrydev.ticket_management_backend.booking.entity.IssuedTicket;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface BookingMapper {

    @Mapping(source = "user.id", target = "userId")
    @Mapping(source = "event.id", target = "eventId")
    @Mapping(source = "event.title", target = "eventTitle")
    @Mapping(source = "event.location", target = "eventLocation")
    @Mapping(source = "event.bannerImageUrl", target = "eventBannerImageUrl")
    @Mapping(source = "event.startDatetime", target = "eventStartDatetime")
    @Mapping(source = "event.endDatetime", target = "eventEndDatetime")
    BookingResponseDTO toBookingResponse(Booking booking);

    List<BookingResponseDTO> toBookingResponseList(List<Booking> bookings);

    @Mapping(source = "ticket.id", target = "ticketId")
    @Mapping(source = "ticket.ticketName", target = "ticketName")
    BookingItemResponseDTO toBookingItemResponse(BookingItem item);

    @Mapping(source = "bookingItem.id", target = "bookingItemId")
    @Mapping(source = "bookingItem.ticket.id", target = "ticketId")
    @Mapping(source = "bookingItem.ticket.ticketName", target = "ticketName")
    @Mapping(source = "bookingItem.unitPrice", target = "unitPrice")
    IssuedTicketResponseDTO toIssuedTicketResponse(IssuedTicket issuedTicket);

    List<IssuedTicketResponseDTO> toIssuedTicketResponseList(List<IssuedTicket> issuedTickets);
}
