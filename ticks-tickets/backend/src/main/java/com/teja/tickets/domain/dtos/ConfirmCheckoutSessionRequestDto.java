package com.teja.tickets.domain.dtos;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ConfirmCheckoutSessionRequestDto {

  @NotBlank(message = "Session ID is required")
  private String sessionId;
}
