package com.spms.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Security configuration (report Section 10; OWASP Top 10:2025 A01, A02, A07).
 *
 * <p>Two filter chains are used:</p>
 * <ol>
 *   <li><b>/api/**</b> - the JSON API implemented by the backend. It is stateless: every
 *       request is authenticated with HTTP Basic over TLS and no session cookie is issued.
 *       CSRF protection is therefore not needed for this chain, because CSRF abuses cookies
 *       that the browser sends automatically.</li>
 *   <li><b>everything else</b> - the Thymeleaf web views built by the front-end member. They use
 *       form login with a session cookie, so CSRF protection stays enabled (the default) and the
 *       session ID is renewed at login to prevent session fixation.</li>
 * </ol>
 * <p>Both chains deny by default: any URL not listed requires authentication.</p>
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    @Order(1)
    SecurityFilterChain apiChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/api/**")
            .authorizeHttpRequests(auth -> auth
                    // Public: registration and read-only search of public car-park information.
                    .requestMatchers(HttpMethod.POST, "/api/auth/register").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/lots", "/api/search").permitAll()
                    // Role-based access control (least privilege).
                    .requestMatchers("/api/admin/**").hasRole("ADMIN")
                    .requestMatchers("/api/attendant/**").hasAnyRole("ATTENDANT", "ADMIN")
                    .requestMatchers("/api/reservations/**").hasRole("DRIVER")
                    .anyRequest().authenticated())
            .httpBasic(Customizer.withDefaults())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .csrf(csrf -> csrf.disable())   // stateless API: no session cookie to abuse (see class comment)
            .headers(h -> h
                    .contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'none'; frame-ancestors 'none'"))
                    .frameOptions(f -> f.deny()));
        return http.build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain webChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                    // Public pages: home, search results, sign-in, registration and static assets.
                    .requestMatchers("/", "/search", "/login", "/register", "/css/**", "/js/**",
                            "/favicon.ico", "/error").permitAll()
                    .requestMatchers("/admin/**").hasRole("ADMIN")
                    .requestMatchers("/attendant/**").hasAnyRole("ATTENDANT", "ADMIN")
                    .requestMatchers("/bookings/**").hasRole("DRIVER")
                    .anyRequest().authenticated())
            // Custom sign-in page (templates/login.html); Spring Security still processes POST /login.
            .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/", false).permitAll())
            .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
            .sessionManagement(s -> s.sessionFixation(f -> f.newSession()))
            .headers(h -> h.contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'self'")));
        // CSRF protection is on by default for this chain; Thymeleaf adds the token to every form.
        return http.build();
    }

    /** Adaptive, salted password hashing with cost factor 12 (NIST SP 800-63B-4). */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
}
