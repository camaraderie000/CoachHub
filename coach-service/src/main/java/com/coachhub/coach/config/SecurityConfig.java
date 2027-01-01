package com.coachhub.coach.config;

import com.coachhub.coach.security.SecurityErrorHandler;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityErrorHandler errorHandler
    ) throws Exception {

        http.csrf(AbstractHttpConfigurer::disable);

        http.formLogin(AbstractHttpConfigurer::disable);

        http.httpBasic(AbstractHttpConfigurer::disable);

        http.logout(AbstractHttpConfigurer::disable);

        http.requestCache(AbstractHttpConfigurer::disable);

        http.sessionManagement(session ->
                session.sessionCreationPolicy(
                        SessionCreationPolicy.STATELESS
                )
        );

        http.authorizeHttpRequests(authorize -> {

            authorize.dispatcherTypeMatchers(
                    DispatcherType.ERROR
            ).permitAll();

            authorize.requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/specializations"
            ).permitAll();

            authorize.requestMatchers(
                    HttpMethod.POST,
                    "/api/v1/coaches"
            ).hasRole("COACH");

            authorize.requestMatchers(
                    "/api/v1/coaches/me",
                    "/api/v1/coaches/me/**"
            ).hasRole("COACH");

            // Match the private /me routes above before the public ID patterns.
            authorize.requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/coaches",
                    "/api/v1/coaches/{coachId}",
                    "/api/v1/coaches/{coachId}/offerings"
            ).permitAll();

            authorize.anyRequest().denyAll();
        });

        http.oauth2ResourceServer(resourceServer ->
                resourceServer
                        .jwt(jwt ->
                                jwt.jwtAuthenticationConverter(
                                        jwtAuthenticationConverter()
                                )
                        )
                        .authenticationEntryPoint(errorHandler)
                        .accessDeniedHandler(errorHandler)
        );

        http.exceptionHandling(exceptions ->
                exceptions
                        .authenticationEntryPoint(errorHandler)
                        .accessDeniedHandler(errorHandler)
        );

        return http.build();
    }

    private JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authorities =
                new JwtGrantedAuthoritiesConverter();

        authorities.setAuthoritiesClaimName("roles");

        authorities.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(
                authorities
        );

        return converter;
    }
}
