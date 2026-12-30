package com.coachhub.coach.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
public class RestClientConfig {

    @Bean
    public RestClient userServiceRestClient(
            RestClient.Builder builder,
            UserServiceProperties properties
    ) {
        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(
                properties.connectTimeout()
        );

        factory.setReadTimeout(
                properties.readTimeout()
        );

        return builder
                .baseUrl(properties.baseUrl())
                .requestFactory(factory)
                .defaultHeader(
                        "X-Service-Name",
                        "coach-service"
                )
                .defaultHeader(
                        "X-Service-Secret",
                        properties.secret()
                )
                .build();
    }
}