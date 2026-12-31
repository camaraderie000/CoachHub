package com.coachhub.user.event;

import com.coachhub.contracts.event.CoachVerifiedEvent;
import com.coachhub.contracts.event.EventEnvelope;
import com.coachhub.contracts.event.EventTopics;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class CoachVerifiedListener {

    private static final Logger log =
            LoggerFactory.getLogger(CoachVerifiedListener.class);

    private final CoachVerifiedEventHandler eventHandler;

    private final ObjectReader eventReader;

    public CoachVerifiedListener(
            CoachVerifiedEventHandler eventHandler,
            ObjectMapper objectMapper
    ) {
        this.eventHandler = eventHandler;

        this.eventReader = objectMapper
                .readerFor(
                        new TypeReference<
                                EventEnvelope<CoachVerifiedEvent>
                                >() {
                        }
                )
                .with(
                        DeserializationFeature.FAIL_ON_TRAILING_TOKENS
                );
    }

    @KafkaListener(
            topics = EventTopics.COACH_VERIFIED,
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consume(
            ConsumerRecord<String, String> record
    ) {

        EventEnvelope<CoachVerifiedEvent> event =
                deserialize(record.value());

        validate(event, record.key());

        try (MDC.MDCCloseable ignored =
                     MDC.putCloseable(
                             "requestId",
                             event.requestId()
                     )) {

            eventHandler.handle(event);

            log.info(
                    "Coach verification event handled, eventId={}, partition={}, offset={}",
                    event.eventId(),
                    record.partition(),
                    record.offset()
            );
        }
    }

    private EventEnvelope<CoachVerifiedEvent> deserialize(
            String payload
    ) {

        if (payload == null || payload.isBlank()) {
            throw new InvalidEventException(
                    "Empty Kafka event"
            );
        }

        try {

            EventEnvelope<CoachVerifiedEvent> event =
                    eventReader.readValue(payload);

            if (event == null) {
                throw new InvalidEventException(
                        "Null Kafka event"
                );
            }

            return event;

        } catch (JsonProcessingException exception) {

            throw new InvalidEventException(
                    "Invalid coach verification event JSON"
            );
        }
    }

    private void validate(
            EventEnvelope<CoachVerifiedEvent> event,
            String key
    ) {

        if (!EventTopics.COACH_VERIFIED.equals(
                event.eventType()
        )) {
            throw new InvalidEventException(
                    "Unexpected event type"
            );
        }

        if (event.version() != 1) {
            throw new InvalidEventException(
                    "Unsupported event version"
            );
        }

        if (!event.data().coachId().toString().equals(key)) {
            throw new InvalidEventException(
                    "Invalid Kafka event key"
            );
        }
    }
}