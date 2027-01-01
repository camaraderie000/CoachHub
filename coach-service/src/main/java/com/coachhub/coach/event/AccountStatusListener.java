package com.coachhub.coach.event;

import com.coachhub.contracts.event.EventEnvelope;
import com.coachhub.contracts.event.UserStatusChangedEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class AccountStatusListener {

    private final ObjectReader reader;
    private final AccountStatusProjection projection;

    public AccountStatusListener(ObjectMapper mapper, AccountStatusProjection projection) {
        this.projection = projection;
        this.reader = mapper.readerFor(new TypeReference<EventEnvelope<UserStatusChangedEvent>>() {})
                .with(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES)
                .with(DeserializationFeature.FAIL_ON_NULL_CREATOR_PROPERTIES)
                .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    }

    @KafkaListener(topics = {UserStatusChangedEvent.BLOCKED, UserStatusChangedEvent.UNBLOCKED},
            groupId = "${spring.kafka.consumer.group-id}")
    public void consume(ConsumerRecord<String, String> record) {
        if (record.value() == null) {
            throw new InvalidAccountEvent();
        }
        EventEnvelope<UserStatusChangedEvent> event;
        try {
            event = reader.readValue(record.value());
        } catch (JsonProcessingException invalidJson) {
            throw new InvalidAccountEvent();
        }
        if (event == null || event.version() != 1 || !record.topic().equals(event.eventType())
                || !record.topic().equals(event.data().topic())
                || !event.data().userId().toString().equals(record.key())) {
            throw new InvalidAccountEvent();
        }
        try (var ignored = MDC.putCloseable("requestId", event.requestId())) {
            projection.apply(event);
        }
    }
}
