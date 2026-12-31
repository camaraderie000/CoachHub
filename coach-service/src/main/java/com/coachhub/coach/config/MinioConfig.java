package com.coachhub.coach.config;

import io.minio.MinioClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class MinioConfig {

    @Bean
    public MinioClient minioClient(
            MinioProperties properties
    ) {
        MinioClient client = MinioClient.builder()
                .endpoint(properties.endpoint())
                .credentials(
                        properties.accessKey(),
                        properties.secretKey()
                )
                .build();

        client.setTimeout(
                properties.connectTimeout().toMillis(),
                properties.writeTimeout().toMillis(),
                properties.readTimeout().toMillis()
        );

        return client;
    }
}