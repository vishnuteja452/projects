package com.teja.tickets.services;

import com.teja.tickets.domain.dtos.CreateCheckoutSessionResponseDto;
import java.util.UUID;

public interface PaymentService {

  CreateCheckoutSessionResponseDto createCheckoutSession(
      UUID userId,
      UUID eventId,
      UUID ticketTypeId
  );

  void handleStripeWebhook(String payload, String sigHeader);
}
