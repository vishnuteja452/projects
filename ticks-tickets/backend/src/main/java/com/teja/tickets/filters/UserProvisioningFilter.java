package com.teja.tickets.filters;

import com.teja.tickets.domain.entities.User;
import com.teja.tickets.repositories.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@RequiredArgsConstructor
public class UserProvisioningFilter extends OncePerRequestFilter {

  private final UserRepository userRepository;

  @Override
  protected void doFilterInternal(
      HttpServletRequest request,
      HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {

    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

    if (authentication != null
        && authentication.isAuthenticated()
        && authentication.getPrincipal() instanceof Jwt jwt) {

      UUID keycloakId = UUID.fromString(jwt.getSubject());

      if (!userRepository.existsById(keycloakId)) {
        String username = jwt.getClaimAsString("preferred_username");
        String displayName = username != null && !username.isBlank()
            ? username
            : jwt.getClaimAsString("name");
        if (displayName == null || displayName.isBlank()) {
          displayName = "user-" + keycloakId.toString().substring(0, 8);
        }

        String email = jwt.getClaimAsString("email");
        if (email == null || email.isBlank()) {
          email = displayName + "@ticks-tickets.local";
        }

        User user = new User();
        user.setId(keycloakId);
        user.setName(displayName);
        user.setEmail(email);

        userRepository.save(user);
      }

    }

    filterChain.doFilter(request, response);
  }
}
