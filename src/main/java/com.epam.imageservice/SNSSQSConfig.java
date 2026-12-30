package com.epam.imageservice;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sqs.SqsClient;

@Configuration
public class SNSSQSConfig {

    @Bean
    public SnsClient snsClient(@Value("${app.s3.region}") String region) {
        return SnsClient.builder()
                .region(Region.of(region))
                .build();
    }

    @Bean
    public SqsClient sqsClient(@Value("${app.s3.region}") String region) {
        return SqsClient.builder()
                .region(Region.of(region))
                .build();
    }

}
