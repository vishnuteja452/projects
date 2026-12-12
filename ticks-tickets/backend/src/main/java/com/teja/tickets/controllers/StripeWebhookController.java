package com.teja.tickets.controllers;

import com.teja.tickets.services.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping(path = "/api/v1/webhooks")
public class StripeWebhookController {

  private final PaymentService paymentService;

  @PostMapping(path = "/stripe")
  public ResponseEntity<Void> handleStripeWebhook(
      @RequestBody String payload,
      @RequestHeader(value = "Stripe-Signature", required = false) String sigHeader
  ) {
    paymentService.handleStripeWebhook(payload, sigHeader);
    return ResponseEntity.ok().build();
  }
}
