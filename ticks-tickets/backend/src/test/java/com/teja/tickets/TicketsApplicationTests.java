package com.teja.tickets;

import static org.assertj.core.api.Assertions.assertThat;

import com.teja.tickets.repositories.EventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = {
    "app.demo-auth.jwt-secret=test-demo-secret-key-at-least-32-chars-long"
})
@ActiveProfiles("vercel")
class TicketsApplicationTests {

  @Autowired
  private EventRepository eventRepository;

  @Test
  void contextLoadsAndSearchWorksOnH2() {
    assertThat(eventRepository.count()).isGreaterThanOrEqualTo(3);

    var matches = eventRepository.searchEvents("Neon", PageRequest.of(0, 10));
    assertThat(matches.getContent()).isNotEmpty();
    assertThat(matches.getContent().getFirst().getName()).contains("Neon");
  }
}
