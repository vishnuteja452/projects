package com.teja.tickets.config;

import com.teja.tickets.domain.entities.Event;
import com.teja.tickets.domain.entities.EventStatusEnum;
import com.teja.tickets.domain.entities.TicketType;
import com.teja.tickets.domain.entities.User;
import com.teja.tickets.repositories.EventRepository;
import com.teja.tickets.repositories.UserRepository;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Seeds sample published events on an empty database for immediate live demos.
 */
@Component
@ConditionalOnProperty(name = "app.demo-seed.enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class DemoDataSeeder implements ApplicationRunner {

  private final EventRepository eventRepository;
  private final UserRepository userRepository;

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (eventRepository.count() > 0) {
      return;
    }

    UUID organizerId = DemoJwtSupport.deterministicUserId("all");
    User organizer = userRepository.findById(organizerId).orElseGet(() -> {
      User demoOrganizer = new User();
      demoOrganizer.setId(organizerId);
      demoOrganizer.setName("demo-all");
      demoOrganizer.setEmail("demo-all@ticks-tickets.local");
      return userRepository.save(demoOrganizer);
    });

    LocalDateTime base = LocalDateTime.now().plusDays(14).withHour(19).withMinute(0).withSecond(0).withNano(0);

    Event concert = createPublishedEvent(
        "Neon Skyline Music Festival",
        "Madison Square Garden, New York",
        base,
        base.plusHours(4),
        organizer,
        List.of(
            tier("General Admission", 49.0, "Main floor standing access", 250),
            tier("VIP Pit Pass", 149.0, "Front-stage access and lounge entry", 60)
        )
    );

    Event summit = createPublishedEvent(
        "Cloud & AI Engineering Summit 2027",
        "Moscone Center, San Francisco",
        base.plusDays(14).withHour(9),
        base.plusDays(14).withHour(18),
        organizer,
        List.of(
            tier("Standard Pass", 79.0, "Full access to keynotes and tracks", 400),
            tier("Workshop Bundle", 199.0, "Includes hands-on labs and speaker Q&A", 80)
        )
    );

    Event acoustic = createPublishedEvent(
        "Indie Acoustic Night",
        "The Troubadour, Los Angeles",
        base.plusDays(28).withHour(20),
        base.plusDays(28).withHour(23),
        organizer,
        List.of(
            tier("Standing Room", 25.0, "General admission floor", 150),
            tier("Balcony Reserved", 65.0, "Seated upper balcony view", 30)
        )
    );

    eventRepository.saveAll(List.of(concert, summit, acoustic));
    log.info("Seeded 3 sample published events for empty demo database");
  }

  private Event createPublishedEvent(
      String name,
      String venue,
      LocalDateTime start,
      LocalDateTime end,
      User organizer,
      List<TicketType> tiers
  ) {
    Event event = Event.builder()
        .name(name)
        .venue(venue)
        .start(start)
        .end(end)
        .salesStart(LocalDateTime.now().minusDays(1))
        .salesEnd(start.minusHours(1))
        .status(EventStatusEnum.PUBLISHED)
        .organizer(organizer)
        .build();

    tiers.forEach(t -> t.setEvent(event));
    event.setTicketTypes(tiers);
    return event;
  }

  private TicketType tier(String name, Double price, String description, Integer totalAvailable) {
    return TicketType.builder()
        .name(name)
        .price(price)
        .description(description)
        .totalAvailable(totalAvailable)
        .build();
  }
}
