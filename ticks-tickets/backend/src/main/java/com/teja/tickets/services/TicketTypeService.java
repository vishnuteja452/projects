package com.teja.tickets.services;

import com.teja.tickets.domain.entities.Ticket;
import java.util.UUID;

public interface TicketTypeService {
  Ticket purchaseTicket(UUID userId, UUID ticketTypeId);

  Ticket purchaseTicket(UUID userId, UUID ticketTypeId, String stripeSessionId);
}
