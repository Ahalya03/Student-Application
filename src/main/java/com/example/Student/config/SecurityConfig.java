
package com.example.Student.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.oauth2.client.OidcBackChannelLogoutHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.oidc.session.InMemoryOidcSessionRegistry;
import org.springframework.security.oauth2.client.oidc.session.OidcSessionRegistry;
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
public class SecurityConfig {

    @Value("${server.servlet.session.cookie.name:JSESSIONID}")
    private String sessionCookieName;

    // Registry to track OIDC sessions
    @Bean
    public OidcSessionRegistry oidcSessionRegistry() {
        return new InMemoryOidcSessionRegistry();
    }

    // Handle Keycloak back-channel logout
    @Bean
    public OidcBackChannelLogoutHandler oidcLogoutHandler(
            OidcSessionRegistry sessionRegistry) {

        OidcBackChannelLogoutHandler handler =
                new OidcBackChannelLogoutHandler(sessionRegistry);

        handler.setSessionCookieName(sessionCookieName);
        return handler;
    }

    @Bean
    public HttpSessionEventPublisher sessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    // Keycloak global logout success handler
    @Bean
    public LogoutSuccessHandler oidcLogoutSuccessHandler(
            ClientRegistrationRepository clientRegistrationRepository) {

        OidcClientInitiatedLogoutSuccessHandler handler =
                new OidcClientInitiatedLogoutSuccessHandler(
                        clientRegistrationRepository);

        handler.setPostLogoutRedirectUri("{baseUrl}/logout-success");
        handler.setDefaultTargetUrl("/logout-success");

        return handler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            OidcSessionRegistry sessionRegistry,
            OidcBackChannelLogoutHandler oidcLogoutHandler,
            LogoutSuccessHandler oidcLogoutSuccessHandler)
            throws Exception {

        http
                .csrf(csrf -> csrf.disable())

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/logout-success",
                                "/logout/local",
                                "/session-status",
                                "/logout/connect/back-channel/**",
                                "/error"
                        ).permitAll()
                        .anyRequest().authenticated()
                )

                .oauth2Login(oauth2 -> oauth2
                        .defaultSuccessUrl("/students", true)
                )

                // Global logout: redirect to Keycloak
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies(sessionCookieName)
                        .logoutSuccessHandler(oidcLogoutSuccessHandler)
                )

                // Receive Keycloak back-channel logout notifications
                .oidcLogout(oidc -> oidc
                        .oidcSessionRegistry(sessionRegistry)
                        .backChannel(backChannel -> backChannel
                                .logoutHandler(oidcLogoutHandler)
                        )
                )

                // Browser requests redirect to Keycloak.
                // Postman/API requests receive JSON 401.
                .exceptionHandling(exception -> exception

                        .defaultAuthenticationEntryPointFor(
                                new LoginUrlAuthenticationEntryPoint(
                                        "/oauth2/authorization/keycloak"
                                ),
                                request -> {
                                    String accept =
                                            request.getHeader("Accept");

                                    return "GET".equalsIgnoreCase(
                                            request.getMethod())
                                            && accept != null
                                            && accept.contains("text/html");
                                }
                        )

                        .defaultAuthenticationEntryPointFor(
                                (request, response, authException) -> {
                                    response.setStatus(
                                            HttpStatus.UNAUTHORIZED.value()
                                    );
                                    response.setCharacterEncoding(
                                            StandardCharsets.UTF_8.name()
                                    );
                                    response.setContentType(
                                            "application/json"
                                    );

                                    response.getWriter().write(
                                            "{"
                                                    + "\"status\":401,"
                                                    + "\"error\":\"Unauthorized\","
                                                    + "\"message\":\"You are not authenticated. Please log in to access this resource.\""
                                                    + "}"
                                    );
                                },
                                request -> true
                        )
                );

        return http.build();
    }
}
