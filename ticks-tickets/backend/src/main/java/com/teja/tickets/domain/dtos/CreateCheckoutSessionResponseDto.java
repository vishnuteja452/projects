package com.teja.tickets.domain.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreateCheckoutSessionResponseDto {

  private String checkoutUrl;
  private String sessionId;
}
