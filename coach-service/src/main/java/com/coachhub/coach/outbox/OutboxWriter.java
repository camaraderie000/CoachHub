package com.coachhub.coach.outbox;

import com.coachhub.contracts.event.EventEnvelope;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutboxWriter {

    private final OutboxRepository outboxRepository;

    private final ObjectMapper objectMapper;

    public OutboxWriter(
            OutboxRepository outboxRepository,
            ObjectMapper objectMapper
    ) {
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void save(
            String eventKey,
            EventEnvelope<?> event
    ) {
        try {

            String payload = objectMapper
                    .writeValueAsString(event);

            outboxRepository.insert(
                    event.eventId(),
                    event.eventType(),
                    eventKey,
                    payload
            );

        } catch (JsonProcessingException exception) {

            throw new IllegalStateException(
                    "Failed to serialize outbox event",
                    exception
            );
        }
    }
}