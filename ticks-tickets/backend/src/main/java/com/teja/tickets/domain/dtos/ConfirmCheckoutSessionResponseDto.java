package com.teja.tickets.domain.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ConfirmCheckoutSessionResponseDto {

  private String sessionId;
  private String paymentStatus;
  private boolean ticketIssued;
}
