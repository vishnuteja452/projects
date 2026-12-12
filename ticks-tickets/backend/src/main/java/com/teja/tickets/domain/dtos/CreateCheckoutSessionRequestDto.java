package com.teja.tickets.domain.dtos;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreateCheckoutSessionRequestDto {

  @NotNull(message = "Event ID is required")
  private UUID eventId;

  @NotNull(message = "Ticket type ID is required")
  private UUID ticketTypeId;
}
