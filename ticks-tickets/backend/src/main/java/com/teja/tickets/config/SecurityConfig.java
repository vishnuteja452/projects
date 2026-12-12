package com.teja.tickets.config;

import com.teja.tickets.filters.UserProvisioningFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

  @Bean
  public SecurityFilterChain filterChain(
      HttpSecurity http,
      UserProvisioningFilter userProvisioningFilter,
      JwtAuthenticationConverter jwtAuthenticationConverter,
      DemoJwtSupport demoJwtSupport) throws Exception {
    http
        .authorizeHttpRequests(authorize ->
            authorize
                .requestMatchers(HttpMethod.GET, "/api/v1/published-events/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/webhooks/stripe").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/auth/mode").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/auth/demo-login").permitAll()
                .requestMatchers("/api/v1/events").hasRole("ORGANIZER")
                .requestMatchers("/api/v1/ticket-validations").hasRole("STAFF")
                // Catch all rule
                .anyRequest().authenticated())
        .csrf(csrf -> csrf.disable())
        .sessionManagement(session ->
            session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

    if (demoJwtSupport.isExternalOidcConfigured()) {
      http
          .oauth2ResourceServer(oauth2 ->
              oauth2.jwt(jwt ->
                  jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)))
          .addFilterAfter(userProvisioningFilter, BearerTokenAuthenticationFilter.class);
    } else if (demoJwtSupport.isDemoAuthActive()) {
      http
          .oauth2ResourceServer(oauth2 ->
              oauth2.jwt(jwt ->
                  jwt.decoder(demoJwtSupport.createDecoder())
                      .jwtAuthenticationConverter(jwtAuthenticationConverter)))
          .addFilterAfter(userProvisioningFilter, BearerTokenAuthenticationFilter.class);
    }

    return http.build();
  }

}
