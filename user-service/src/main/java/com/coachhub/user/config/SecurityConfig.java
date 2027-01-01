package com.coachhub.user.config;

import com.coachhub.user.security.InternalServiceAccess;
import com.coachhub.user.security.SecurityErrorHandler;
import jakarta.servlet.DispatcherType;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PasswordRecoveryProperties.class)
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityErrorHandler securityErrorHandler,
            InternalServiceAccess internalServiceAccess,
            Environment environment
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
                    HttpMethod.POST,
                    "/api/v1/auth/register",
                    "/api/v1/auth/verify-email",
                    "/api/v1/auth/resend-code",
                    "/api/v1/auth/login",
                    "/api/v1/auth/refresh",
                    "/api/v1/auth/logout",
                    "/api/v1/auth/forgot-password",
                    "/api/v1/auth/reset-password"
            ).permitAll();

            if (environment.acceptsProfiles(
                    Profiles.of("local")
            )) {

                authorize.requestMatchers(
                        HttpMethod.GET,
                        "/dev/mailbox"
                ).permitAll();
            }

            authorize.requestMatchers(
                    HttpMethod.GET,
                    "/internal/v1/accounts/{userId}/status"
            ).access(internalServiceAccess.gateway());

            authorize.requestMatchers(
                    HttpMethod.GET,
                    "/internal/v1/accounts/{userId}/public"
            ).access(internalServiceAccess.coach());

            authorize.requestMatchers(
                    "/internal/**"
            ).denyAll();

            authorize.requestMatchers(
                    HttpMethod.POST,
                    "/api/v1/admin/users/*/block",
                    "/api/v1/admin/users/*/unblock"
            ).hasRole("ADMIN");

            authorize.requestMatchers("/api/v1/admin/**").denyAll();

            authorize.anyRequest().authenticated();
        });

        http.oauth2ResourceServer(resourceServer ->
                resourceServer
                        .jwt(jwt ->
                                jwt.jwtAuthenticationConverter(
                                        jwtAuthenticationConverter()
                                )
                        )
                        .authenticationEntryPoint(
                                securityErrorHandler
                        )
                        .accessDeniedHandler(
                                securityErrorHandler
                        )
        );

        http.exceptionHandling(exceptions ->
                exceptions
                        .authenticationEntryPoint(
                                securityErrorHandler
                        )
                        .accessDeniedHandler(
                                securityErrorHandler
                        )
        );

        return http.build();
    }

    private JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authoritiesConverter =
                new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthoritiesClaimName("roles");

        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter authenticationConverter =
                new JwtAuthenticationConverter();

        authenticationConverter.setJwtGrantedAuthoritiesConverter(
                authoritiesConverter
        );

        return authenticationConverter;
    }
}
