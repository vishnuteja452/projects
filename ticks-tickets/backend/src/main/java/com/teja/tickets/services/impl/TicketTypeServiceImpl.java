package com.teja.tickets.services.impl;

import com.teja.tickets.domain.entities.Ticket;
import com.teja.tickets.domain.entities.TicketStatusEnum;
import com.teja.tickets.domain.entities.TicketType;
import com.teja.tickets.domain.entities.User;
import com.teja.tickets.exceptions.TicketTypeNotFoundException;
import com.teja.tickets.exceptions.TicketsSoldOutException;
import com.teja.tickets.exceptions.UserNotFoundException;
import com.teja.tickets.repositories.TicketRepository;
import com.teja.tickets.repositories.TicketTypeRepository;
import com.teja.tickets.repositories.UserRepository;
import com.teja.tickets.services.QrCodeService;
import com.teja.tickets.services.TicketTypeService;
import jakarta.transaction.Transactional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TicketTypeServiceImpl implements TicketTypeService {

  private final UserRepository userRepository;
  private final TicketTypeRepository ticketTypeRepository;
  private final TicketRepository ticketRepository;
  private final QrCodeService qrCodeService;

  @Override
  @Transactional
  public Ticket purchaseTicket(UUID userId, UUID ticketTypeId) {
    return purchaseTicket(userId, ticketTypeId, null);
  }

  @Override
  @Transactional
  public Ticket purchaseTicket(UUID userId, UUID ticketTypeId, String stripeSessionId) {
    if (stripeSessionId != null && ticketRepository.existsByStripeSessionId(stripeSessionId)) {
      return null;
    }

    User user = userRepository.findById(userId).orElseThrow(() -> new UserNotFoundException(
        String.format("User with ID %s was not found", userId)
    ));

    TicketType ticketType = ticketTypeRepository.findByIdWithLock(ticketTypeId)
        .orElseThrow(() -> new TicketTypeNotFoundException(
            String.format("Ticket type with ID %s was not found", ticketTypeId)
        ));

    int purchasedTickets = ticketRepository.countByTicketTypeId(ticketType.getId());
    Integer totalAvailable = ticketType.getTotalAvailable();

    if (totalAvailable != null && purchasedTickets + 1 > totalAvailable) {
      throw new TicketsSoldOutException();
    }

    Ticket ticket = new Ticket();
    ticket.setStatus(TicketStatusEnum.PURCHASED);
    ticket.setTicketType(ticketType);
    ticket.setPurchaser(user);
    ticket.setStripeSessionId(stripeSessionId);

    Ticket savedTicket = ticketRepository.save(ticket);
    qrCodeService.generateQrCode(savedTicket);

    return ticketRepository.save(savedTicket);
  }
}
