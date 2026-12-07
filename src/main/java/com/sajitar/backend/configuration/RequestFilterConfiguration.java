package com.sajitar.backend.configuration;

import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.HEAD;
import static org.springframework.http.HttpMethod.POST;

import org.springframework.boot.actuate.autoconfigure.endpoint.web.WebEndpointProperties;
import org.springframework.boot.actuate.autoconfigure.web.server.ManagementServerProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

import com.sajitar.backend.adapter.in.web.BearerAuthenticationEntryPoint;
import com.sajitar.backend.adapter.in.web.BearerSessionAuthenticationFilter;
import com.sajitar.backend.adapter.in.web.Routes;
import com.sajitar.backend.domain.port.token.AccessTokenDecoder;
import com.sajitar.backend.domain.port.token.SessionStore;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(ManagementServerProperties.class)
class RequestFilterConfiguration {

    @Bean
    @Order(1)
    SecurityFilterChain createProfileFilterChain(
            final HttpSecurity http,
            final AccessTokenDecoder accessTokens,
            final SessionStore sessions) throws Exception {
        return http
                .securityMatchers(matchers -> matchers.requestMatchers(POST, Routes.PROFILE))
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(
                        new BearerSessionAuthenticationFilter(accessTokens, sessions),
                        AuthorizationFilter.class)
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }

    @Bean
    @Order(2)
    @Profile("!PRODUCTION")
    SecurityFilterChain publicFilterChain(final HttpSecurity http) throws Exception {
        return publicChain(http, true);
    }

    @Bean
    @Order(2)
    @Profile("PRODUCTION")
    SecurityFilterChain productionPublicFilterChain(final HttpSecurity http) throws Exception {
        return publicChain(http, false);
    }

    @Bean
    @Order(3)
    @Profile("PRODUCTION")
    SecurityFilterChain productionHealthFilterChain(
            final HttpSecurity http,
            final WebEndpointProperties web,
            final ManagementServerProperties management) throws Exception {
        final var health = healthPath(management.getBasePath(), web.getBasePath());
        return http
                .securityMatchers(matchers -> matchers
                        .requestMatchers(GET, health)
                        .requestMatchers(HEAD, health))
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }

    @Bean
    @Order(4)
    @Profile("PRODUCTION")
    SecurityFilterChain productionDeniedFilterChain(
            final HttpSecurity http,
            final BearerAuthenticationEntryPoint entryPoint,
            final AccessTokenDecoder accessTokens,
            final SessionStore sessions,
            final WebEndpointProperties web,
            final ManagementServerProperties management) throws Exception {
        final var root = endpointRoot(management.getBasePath(), web.getBasePath());
        final var port = management.getPort();
        return http
                .securityMatchers(matchers -> matchers.requestMatchers(request -> denied(request, root, port)))
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler((_, response, _) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.flushBuffer();
                        }))
                .addFilterBefore(
                        new BearerSessionAuthenticationFilter(accessTokens, sessions),
                        AuthorizationFilter.class)
                .authorizeHttpRequests(auth -> auth.anyRequest().denyAll())
                .build();
    }

    @Bean
    @Order(5)
    SecurityFilterChain apiFilterChain(
            final HttpSecurity http,
            final BearerAuthenticationEntryPoint entryPoint,
            final AccessTokenDecoder accessTokens,
            final SessionStore sessions) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(entryPoint))
                .addFilterBefore(
                        new BearerSessionAuthenticationFilter(accessTokens, sessions),
                        AuthorizationFilter.class)
                .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
                .build();
    }

    private static SecurityFilterChain publicChain(final HttpSecurity http, final boolean documentation)
            throws Exception {
        return http
                .securityMatchers(matchers -> {
                    matchers.requestMatchers(POST, Routes.PROFILE + "/password/recovery/confirm",
                            Routes.PROFILE + "/password/recovery")
                            .requestMatchers(POST, Routes.TOKEN + "/sessions/email/verification",
                                    Routes.TOKEN + "/sessions/two-factor",
                                    Routes.TOKEN + "/sessions/refresh",
                                    Routes.TOKEN + "/sessions")
                            .requestMatchers(GET, Routes.TERM + "/current");
                    if (documentation) {
                        matchers.requestMatchers(
                                "/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**")
                                .requestMatchers("/actuator", "/actuator/**");
                    }
                })
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }

    static boolean denied(final HttpServletRequest request, final String root, final Integer port) {
        if (onManagementPort(port, request.getLocalPort())) {
            return true;
        }
        final var path = requestPath(request);
        return documentation(path) || managementPath(path, root);
    }

    static boolean onManagementPort(final Integer port, final int localPort) {
        return port != null && port > 0 && localPort == port;
    }

    static String requestPath(final HttpServletRequest request) {
        final var uri = request.getRequestURI();
        if (uri == null || uri.isEmpty()) {
            return "";
        }
        final var context = request.getContextPath();
        if (context != null && !context.isEmpty() && uri.startsWith(context)) {
            final var path = uri.substring(context.length());
            return path.isEmpty() ? "/" : path;
        }
        return uri;
    }

    static boolean documentation(final String path) {
        return "/v3/api-docs".equals(path)
                || path.startsWith("/v3/api-docs/")
                || "/swagger-ui.html".equals(path)
                || "/swagger-ui".equals(path)
                || path.startsWith("/swagger-ui/")
                || "/webjars".equals(path)
                || path.startsWith("/webjars/");
    }

    static boolean managementPath(final String path, final String root) {
        if (root == null || root.isEmpty() || "/".equals(root)) {
            return false;
        }
        return path.equals(root) || path.startsWith(root + "/");
    }

    static String endpointRoot(final String serverBase, final String endpointBase) {
        final var server = canonical(serverBase);
        final var endpoints = canonical(endpointBase);
        if (server.isEmpty()) {
            return endpoints;
        }
        if (endpoints.isEmpty()) {
            return server;
        }
        return server + endpoints;
    }

    static String healthPath(final String serverBase, final String endpointBase) {
        final var root = endpointRoot(serverBase, endpointBase);
        return root.isEmpty() ? "/health" : root + "/health";
    }

    static String canonical(final String path) {
        if (path == null || path.isBlank() || "/".equals(path)) {
            return "";
        }
        var value = path.strip();
        if (!value.startsWith("/")) {
            value = "/" + value;
        }
        if (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }

}
