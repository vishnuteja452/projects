package com.teja.tickets.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

/**
 * Provides HMAC-SHA256 demo JWT issuance and validation when external OIDC is unconfigured.
 */
@Component
public class DemoJwtSupport {

  private static final Map<String, List<String>> PERSONA_ROLES = Map.of(
      "all", List.of("ROLE_ORGANIZER", "ROLE_ATTENDEE", "ROLE_STAFF"),
      "organizer", List.of("ROLE_ORGANIZER", "ROLE_ATTENDEE"),
      "attendee", List.of("ROLE_ATTENDEE"),
      "staff", List.of("ROLE_STAFF")
  );

  @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri:}")
  private String jwtIssuerUri;

  @Value("${app.demo-auth.enabled:false}")
  private boolean demoAuthEnabled;

  @Value("${app.demo-auth.jwt-secret:}")
  private String demoJwtSecret;

  public boolean isExternalOidcConfigured() {
    return jwtIssuerUri != null && !jwtIssuerUri.isBlank();
  }

  public boolean isDemoAuthActive() {
    return !isExternalOidcConfigured()
        && demoAuthEnabled
        && demoJwtSecret != null
        && demoJwtSecret.getBytes(StandardCharsets.UTF_8).length >= 32;
  }

  public String getAuthMode() {
    if (isExternalOidcConfigured()) {
      return "oidc";
    }
    if (isDemoAuthActive()) {
      return "demo";
    }
    return "unconfigured";
  }

  public static UUID deterministicUserId(String persona) {
    String normalized = normalizePersona(persona);
    return UUID.nameUUIDFromBytes(("ticks-tickets-demo-" + normalized).getBytes(StandardCharsets.UTF_8));
  }

  public static String normalizePersona(String persona) {
    if (persona == null || persona.isBlank()) {
      return "all";
    }
    String key = persona.trim().toLowerCase(Locale.ROOT);
    if (!PERSONA_ROLES.containsKey(key)) {
      throw new IllegalArgumentException("Unsupported demo persona: " + persona);
    }
    return key;
  }

  public JwtDecoder createDecoder() {
    return NimbusJwtDecoder.withSecretKey(secretKey())
        .macAlgorithm(MacAlgorithm.HS256)
        .build();
  }

  public DemoTokenPayload issueDemoToken(String persona) {
    if (!isDemoAuthActive()) {
      throw new IllegalStateException("Demo authentication is disabled");
    }

    String normalized = normalizePersona(persona);
    List<String> roles = PERSONA_ROLES.get(normalized);
    UUID userId = deterministicUserId(normalized);
    String username = "demo-" + normalized;
    String email = username + "@ticks-tickets.local";

    Instant now = Instant.now();
    Instant expiresAt = now.plus(12, ChronoUnit.HOURS);

    JwtClaimsSet claims = JwtClaimsSet.builder()
        .issuer("ticks-tickets-demo")
        .subject(userId.toString())
        .issuedAt(now)
        .expiresAt(expiresAt)
        .claim("preferred_username", username)
        .claim("email", email)
        .claim("realm_access", Map.of("roles", roles))
        .build();

    JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(secretKey()));
    JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
    String tokenValue = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

    return new DemoTokenPayload(
        tokenValue,
        expiresAt.getEpochSecond(),
        new DemoProfile(userId.toString(), username, email, roles)
    );
  }

  private SecretKey secretKey() {
    return new SecretKeySpec(demoJwtSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
  }

  public record DemoTokenPayload(String accessToken, long expiresAt, DemoProfile profile) {
  }

  public record DemoProfile(
      String sub,
      String preferred_username,
      String email,
      List<String> roles
  ) {
  }
}
