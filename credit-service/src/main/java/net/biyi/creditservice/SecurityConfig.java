package net.biyi.creditservice;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, JwtAuthConverter converter) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ASYNC, jakarta.servlet.DispatcherType.ERROR).permitAll()
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers("/api/advisor/**").hasRole("CONSEILLER")
                        .requestMatchers("/api/requests/mine", "/api/telegram/**").hasRole("CLIENT")
                        .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/requests").hasRole("CLIENT")
                        .requestMatchers("/api/requests/*").hasAnyRole("CLIENT", "CONSEILLER")
                        .requestMatchers("/mcp", "/mcp/**").hasRole("BOT")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(o -> o.jwt(jwt -> jwt.jwtAuthenticationConverter(converter)))
                .build();
    }
}
