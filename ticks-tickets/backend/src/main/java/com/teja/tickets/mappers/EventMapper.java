package com.teja.tickets.mappers;

import com.teja.tickets.domain.CreateEventRequest;
import com.teja.tickets.domain.CreateTicketTypeRequest;
import com.teja.tickets.domain.UpdateEventRequest;
import com.teja.tickets.domain.UpdateTicketTypeRequest;
import com.teja.tickets.domain.dtos.CreateEventRequestDto;
import com.teja.tickets.domain.dtos.CreateEventResponseDto;
import com.teja.tickets.domain.dtos.CreateTicketTypeRequestDto;
import com.teja.tickets.domain.dtos.GetEventDetailsResponseDto;
import com.teja.tickets.domain.dtos.GetEventDetailsTicketTypesResponseDto;
import com.teja.tickets.domain.dtos.GetPublishedEventDetailsResponseDto;
import com.teja.tickets.domain.dtos.GetPublishedEventDetailsTicketTypesResponseDto;
import com.teja.tickets.domain.dtos.ListEventResponseDto;
import com.teja.tickets.domain.dtos.ListEventTicketTypeResponseDto;
import com.teja.tickets.domain.dtos.ListPublishedEventResponseDto;
import com.teja.tickets.domain.dtos.UpdateEventRequestDto;
import com.teja.tickets.domain.dtos.UpdateEventResponseDto;
import com.teja.tickets.domain.dtos.UpdateTicketTypeRequestDto;
import com.teja.tickets.domain.dtos.UpdateTicketTypeResponseDto;
import com.teja.tickets.domain.entities.Event;
import com.teja.tickets.domain.entities.TicketType;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface EventMapper {

  CreateTicketTypeRequest fromDto(CreateTicketTypeRequestDto dto);

  CreateEventRequest fromDto(CreateEventRequestDto dto);

  CreateEventResponseDto toDto(Event event);

  ListEventTicketTypeResponseDto toDto(TicketType ticketType);

  ListEventResponseDto toListEventResponseDto(Event event);

  GetEventDetailsTicketTypesResponseDto toGetEventDetailsTicketTypesResponseDto(
      TicketType ticketType);

  GetEventDetailsResponseDto toGetEventDetailsResponseDto(Event event);

  UpdateTicketTypeRequest fromDto(UpdateTicketTypeRequestDto dto);

  UpdateEventRequest fromDto(UpdateEventRequestDto dto);

  UpdateTicketTypeResponseDto toUpdateTicketTypeResponseDto(TicketType ticketType);

  UpdateEventResponseDto toUpdateEventResponseDto(Event event);

  ListPublishedEventResponseDto toListPublishedEventResponseDto(Event event);

  GetPublishedEventDetailsTicketTypesResponseDto toGetPublishedEventDetailsTicketTypesResponseDto(
      TicketType ticketType);

  GetPublishedEventDetailsResponseDto toGetPublishedEventDetailsResponseDto(Event event);
}
