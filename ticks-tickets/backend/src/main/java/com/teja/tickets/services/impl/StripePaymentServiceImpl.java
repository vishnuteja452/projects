package com.teja.tickets.services.impl;

import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.EventDataObjectDeserializer;
import com.stripe.model.checkout.Session;
import com.stripe.net.RequestOptions;
import com.stripe.net.Webhook;
import com.stripe.param.checkout.SessionCreateParams;
import com.teja.tickets.domain.dtos.ConfirmCheckoutSessionResponseDto;
import com.teja.tickets.domain.dtos.CreateCheckoutSessionResponseDto;
import com.teja.tickets.domain.entities.EventStatusEnum;
import com.teja.tickets.domain.entities.TicketType;
import com.teja.tickets.exceptions.PaymentProcessingException;
import com.teja.tickets.exceptions.TicketTypeNotFoundException;
import com.teja.tickets.exceptions.TicketsSoldOutException;
import com.teja.tickets.exceptions.UserNotFoundException;
import com.teja.tickets.repositories.TicketRepository;
import com.teja.tickets.repositories.TicketTypeRepository;
import com.teja.tickets.repositories.UserRepository;
import com.teja.tickets.services.PaymentService;
import com.teja.tickets.services.TicketTypeService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class StripePaymentServiceImpl implements PaymentService {

  private final UserRepository userRepository;
  private final TicketTypeRepository ticketTypeRepository;
  private final TicketRepository ticketRepository;
  private final TicketTypeService ticketTypeService;

  @Value("${stripe.secret-key:}")
  private String stripeSecretKey;

  @Value("${stripe.webhook-secret:}")
  private String stripeWebhookSecret;

  @Value("${app.frontend-url:http://localhost:5173}")
  private String frontendUrl;

  @Override
  public CreateCheckoutSessionResponseDto createCheckoutSession(
      UUID userId,
      UUID eventId,
      UUID ticketTypeId
  ) {
    if (!userRepository.existsById(userId)) {
      throw new UserNotFoundException(
          String.format("User with ID %s was not found", userId)
      );
    }

    TicketType ticketType = ticketTypeRepository.findById(ticketTypeId)
        .orElseThrow(() -> new TicketTypeNotFoundException(
            String.format("Ticket type with ID %s was not found", ticketTypeId)
        ));

    if (ticketType.getEvent() == null || !ticketType.getEvent().getId().equals(eventId)) {
      throw new TicketTypeNotFoundException("Ticket type does not belong to the specified event");
    }

    if (ticketType.getEvent().getStatus() != EventStatusEnum.PUBLISHED) {
      throw new PaymentProcessingException("Tickets can only be purchased for published events");
    }

    int purchasedTickets = ticketRepository.countByTicketTypeId(ticketTypeId);
    Integer totalAvailable = ticketType.getTotalAvailable();
    if (totalAvailable != null && purchasedTickets + 1 > totalAvailable) {
      throw new TicketsSoldOutException();
    }

    long unitAmountCents = BigDecimal.valueOf(ticketType.getPrice())
        .setScale(2, RoundingMode.HALF_UP)
        .movePointRight(2)
        .longValueExact();

    if (unitAmountCents == 0) {
      ticketTypeService.purchaseTicket(userId, ticketTypeId);
      String freeRedirect = String.format(
          "%s/events/%s/purchase/%s?payment=success",
          frontendUrl, eventId, ticketTypeId
      );
      return new CreateCheckoutSessionResponseDto(freeRedirect, "free");
    }

    if (stripeSecretKey == null || stripeSecretKey.isBlank()) {
      String demoSessionId = "demo_" + UUID.randomUUID();
      ticketTypeService.purchaseTicket(userId, ticketTypeId, demoSessionId);
      String demoRedirect = String.format(
          "%s/events/%s/purchase/%s?payment=success&session_id=%s",
          frontendUrl, eventId, ticketTypeId, demoSessionId
      );
      log.info("Stripe secret key not set; issued ticket via demo checkout session {}", demoSessionId);
      return new CreateCheckoutSessionResponseDto(demoRedirect, demoSessionId);
    }

    String successUrl = String.format(
        "%s/events/%s/purchase/%s?payment=success&session_id={CHECKOUT_SESSION_ID}",
        frontendUrl, eventId, ticketTypeId
    );
    String cancelUrl = String.format(
        "%s/events/%s/purchase/%s?payment=cancelled",
        frontendUrl, eventId, ticketTypeId
    );

    String itemTitle = String.format(
        "%s - %s",
        ticketType.getEvent().getName(),
        ticketType.getName()
    );

    SessionCreateParams.LineItem.PriceData.ProductData.Builder productDataBuilder =
        SessionCreateParams.LineItem.PriceData.ProductData.builder()
            .setName(itemTitle);
    if (ticketType.getDescription() != null && !ticketType.getDescription().isBlank()) {
      productDataBuilder.setDescription(ticketType.getDescription());
    }
    SessionCreateParams.LineItem.PriceData.ProductData productData = productDataBuilder.build();

    SessionCreateParams.LineItem.PriceData priceData =
        SessionCreateParams.LineItem.PriceData.builder()
            .setCurrency("usd")
            .setUnitAmount(unitAmountCents)
            .setProductData(productData)
            .build();

    SessionCreateParams.LineItem lineItem =
        SessionCreateParams.LineItem.builder()
            .setQuantity(1L)
            .setPriceData(priceData)
            .build();

    SessionCreateParams params = SessionCreateParams.builder()
        .setMode(SessionCreateParams.Mode.PAYMENT)
        .setSuccessUrl(successUrl)
        .setCancelUrl(cancelUrl)
        .addLineItem(lineItem)
        .putMetadata("userId", userId.toString())
        .putMetadata("eventId", eventId.toString())
        .putMetadata("ticketTypeId", ticketTypeId.toString())
        .build();

    try {
      RequestOptions requestOptions = RequestOptions.builder()
          .setApiKey(stripeSecretKey)
          .build();
      Session session = Session.create(params, requestOptions);
      return new CreateCheckoutSessionResponseDto(session.getUrl(), session.getId());
    } catch (StripeException ex) {
      throw new PaymentProcessingException(
          "Unable to start Stripe Checkout: " + ex.getMessage(), ex
      );
    }
  }

  @Override
  public ConfirmCheckoutSessionResponseDto confirmCheckoutSession(UUID userId, String sessionId) {
    if ("free".equalsIgnoreCase(sessionId) || sessionId.startsWith("demo_")) {
      return new ConfirmCheckoutSessionResponseDto(sessionId, "paid", true);
    }

    if (stripeSecretKey == null || stripeSecretKey.isBlank()) {
      throw new PaymentProcessingException("Stripe secret key is not configured");
    }

    try {
      RequestOptions requestOptions = RequestOptions.builder()
          .setApiKey(stripeSecretKey)
          .build();
      Session session = Session.retrieve(sessionId, requestOptions);

      String sessionUserId = session.getMetadata() != null
          ? session.getMetadata().get("userId")
          : null;
      String ticketTypeIdRaw = session.getMetadata() != null
          ? session.getMetadata().get("ticketTypeId")
          : null;

      if (sessionUserId == null || !sessionUserId.equals(userId.toString())) {
        throw new PaymentProcessingException("Checkout session does not belong to the authenticated user");
      }
      if (ticketTypeIdRaw == null) {
        throw new PaymentProcessingException("Stripe session metadata is missing ticketTypeId");
      }
      if (!"paid".equalsIgnoreCase(session.getPaymentStatus())) {
        throw new PaymentProcessingException("Payment has not been completed for this session");
      }

      boolean alreadyIssued = ticketRepository.existsByStripeSessionId(session.getId());
      if (!alreadyIssued) {
        ticketTypeService.purchaseTicket(userId, UUID.fromString(ticketTypeIdRaw), session.getId());
        log.info("Confirmed and issued ticket for session {} (user {}, ticketType {})",
            session.getId(), userId, ticketTypeIdRaw);
      }

      return new ConfirmCheckoutSessionResponseDto(session.getId(), session.getPaymentStatus(), true);
    } catch (StripeException ex) {
      throw new PaymentProcessingException(
          "Unable to verify Stripe Checkout session: " + ex.getMessage(), ex
      );
    }
  }

  @Override
  public void handleStripeWebhook(String payload, String sigHeader) {
    if (stripeWebhookSecret == null || stripeWebhookSecret.isBlank()) {
      throw new PaymentProcessingException(
          "Stripe webhook secret is not configured. Set STRIPE_WEBHOOK_SECRET."
      );
    }
    if (sigHeader == null || sigHeader.isBlank()) {
      throw new PaymentProcessingException("Missing Stripe-Signature header");
    }

    Event event;
    try {
      event = Webhook.constructEvent(payload, sigHeader, stripeWebhookSecret);
    } catch (SignatureVerificationException ex) {
      throw new PaymentProcessingException("Invalid Stripe webhook signature", ex);
    }

    if ("checkout.session.completed".equals(event.getType())) {
      Session session = extractCheckoutSession(event);
      if (session == null) {
        log.warn("Stripe event {} did not deserialize to a Checkout Session", event.getId());
        return;
      }

      if (!"paid".equalsIgnoreCase(session.getPaymentStatus())) {
        log.info("Ignoring unpaid checkout session {}", session.getId());
        return;
      }

      String userIdRaw = session.getMetadata().get("userId");
      String ticketTypeIdRaw = session.getMetadata().get("ticketTypeId");
      if (userIdRaw == null || ticketTypeIdRaw == null) {
        throw new PaymentProcessingException(
            "Stripe session metadata is missing userId or ticketTypeId"
        );
      }

      UUID userId = UUID.fromString(userIdRaw);
      UUID ticketTypeId = UUID.fromString(ticketTypeIdRaw);
      ticketTypeService.purchaseTicket(userId, ticketTypeId, session.getId());
      log.info("Issued ticket for session {} (user {}, ticketType {})",
          session.getId(), userId, ticketTypeId);
    }
  }

  private Session extractCheckoutSession(Event event) {
    EventDataObjectDeserializer deserializer = event.getDataObjectDeserializer();
    if (deserializer.getObject().isPresent()
        && deserializer.getObject().get() instanceof Session session) {
      return session;
    }
    try {
      if (deserializer.deserializeUnsafe() instanceof Session session) {
        return session;
      }
    } catch (Exception ex) {
      log.warn("Failed unsafe deserialization for Stripe event {}", event.getId(), ex);
    }
    return null;
  }
}
