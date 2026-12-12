package com.teja.tickets.controllers;

import com.teja.tickets.config.DemoJwtSupport;
import com.teja.tickets.config.DemoJwtSupport.DemoTokenPayload;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes the active authentication mode and built-in demo login when external OIDC is disabled.
 */
@RestController
@RequestMapping(path = "/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

  private final DemoJwtSupport demoJwtSupport;

  @GetMapping(path = "/mode")
  public ResponseEntity<Map<String, String>> getAuthMode() {
    return ResponseEntity.ok(Map.of("mode", demoJwtSupport.getAuthMode()));
  }

  @PostMapping(path = "/demo-login")
  public ResponseEntity<?> demoLogin(@RequestBody(required = false) DemoLoginRequest request) {
    if (!demoJwtSupport.isDemoAuthActive()) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN)
          .body(Map.of("error", "Demo authentication is disabled"));
    }

    String persona = request != null ? request.persona() : "all";
    try {
      DemoTokenPayload payload = demoJwtSupport.issueDemoToken(persona);
      return ResponseEntity.ok(payload);
    } catch (IllegalArgumentException ex) {
      return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }
  }

  public record DemoLoginRequest(String persona) {
  }
}
