package com.coachhub.coach.client;

import com.coachhub.coach.exception.BusinessException;
import com.coachhub.coach.exception.ErrorCode;
import com.coachhub.coach.web.RequestIdFilter;
import org.slf4j.MDC;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.UUID;

@Component
public class UserServiceClient {

    private final RestClient restClient;

    public UserServiceClient(
            RestClient userServiceRestClient
    ) {
        this.restClient = userServiceRestClient;
    }

    public PublicUserResponse requireActiveUser(UUID userId) {

        PublicUserResponse response;

        try {

            response = restClient.get()
                    .uri(
                            "/internal/v1/accounts/{userId}/public",
                            userId
                    )
                    .headers(headers -> {

                        String requestId = MDC.get(
                                RequestIdFilter.ATTRIBUTE_NAME
                        );

                        if (requestId != null) {

                            headers.set(
                                    RequestIdFilter.HEADER_NAME,
                                    requestId
                            );
                        }
                    })
                    .retrieve()
                    .body(PublicUserResponse.class);

        } catch (HttpClientErrorException.NotFound exception) {

            throw new BusinessException(
                    ErrorCode.ACCOUNT_INACTIVE
            );

        } catch (RestClientException exception) {

            throw new BusinessException(
                    ErrorCode.USER_SERVICE_UNAVAILABLE
            );
        }

        if (response == null
                || !userId.equals(response.userId())
                || response.displayName() == null
                || response.displayName().isBlank()) {

            throw new BusinessException(
                    ErrorCode.USER_SERVICE_UNAVAILABLE
            );
        }

        if (!response.active()) {

            throw new BusinessException(
                    ErrorCode.ACCOUNT_INACTIVE
            );
        }

        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken token
                && token.getToken().getSubject().equals(userId.toString())) {
            // Access tokens from before migration 006 belong to revision zero.
            Object value = token.getToken().getClaims().getOrDefault("accountRevision", 0L);
            if (!(value instanceof Number number) || number.longValue() != response.moderationRevision()) {
                throw new BusinessException(ErrorCode.UNAUTHORIZED);
            }
        }

        return response;
    }
}
