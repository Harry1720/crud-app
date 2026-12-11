package com.harrydev.ticket_management_backend.event.mapper;

import com.harrydev.ticket_management_backend.event.dto.response.EventResponseDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface EventSearchMapper {

    List<EventResponseDTO> searchPublicEvents(
            @Param("keyword") String keyword,
            @Param("categoryId") Long categoryId,
            @Param("date") LocalDate date,
            @Param("limit") int limit,
            @Param("offset") int offset);

    long countPublicEvents(
            @Param("keyword") String keyword,
            @Param("categoryId") Long categoryId,
            @Param("date") LocalDate date);
}
