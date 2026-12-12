package com.teja.tickets.controllers;

import static com.teja.tickets.util.JwtUtil.parseUserId;

import com.teja.tickets.domain.dtos.CreateCheckoutSessionRequestDto;
import com.teja.tickets.domain.dtos.CreateCheckoutSessionResponseDto;
import com.teja.tickets.services.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping(path = "/api/v1/payments")
public class PaymentController {

  private final PaymentService paymentService;

  @PostMapping(path = "/checkout-session")
  public ResponseEntity<CreateCheckoutSessionResponseDto> createCheckoutSession(
      @AuthenticationPrincipal Jwt jwt,
      @Valid @RequestBody CreateCheckoutSessionRequestDto request
  ) {
    CreateCheckoutSessionResponseDto response = paymentService.createCheckoutSession(
        parseUserId(jwt),
        request.getEventId(),
        request.getTicketTypeId()
    );
    return ResponseEntity.ok(response);
  }
}
