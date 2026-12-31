package com.coachhub.coach.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
@ConditionalOnProperty(
        name = "app.outbox.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class OutboxPublisher {

    private static final Logger log =
            LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxRepository outboxRepository;

    private final KafkaTemplate<String, String> kafkaTemplate;

    private final int batchSize;

    public OutboxPublisher(
            OutboxRepository outboxRepository,
            KafkaTemplate<String, String> kafkaTemplate,
            @Value("${app.outbox.batch-size:10}")
            int batchSize
    ) {
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.batchSize = batchSize;
    }

    @Scheduled(
            fixedDelayString = "${app.outbox.poll-interval-ms:2000}"
    )
    public void publishPendingEvents() {

        for (int index = 0; index < batchSize; index++) {

            Optional<OutboxEvent> candidate =
                    outboxRepository.claimNext();

            if (candidate.isEmpty()) {
                return;
            }

            boolean published = publish(candidate.get());

            if (!published) {
                return;
            }
        }
    }

    private boolean publish(OutboxEvent event) {

        try {

            kafkaTemplate.send(
                    event.topic(),
                    event.eventKey(),
                    event.payload()
            ).get(20, TimeUnit.SECONDS);

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            log.warn(
                    "Outbox publisher interrupted, eventId={}",
                    event.eventId()
            );

            return false;

        } catch (ExecutionException
                 | TimeoutException
                 | RuntimeException exception) {

            log.warn(
                    "Kafka publication failed, eventId={}, attempt={}",
                    event.eventId(),
                    event.attempts()
            );

            outboxRepository.scheduleRetry(event);

            return false;
        }

        boolean updated = outboxRepository.markPublished(event);

        if (!updated) {

            log.warn(
                    "Outbox lease lost, eventId={}",
                    event.eventId()
            );

            return false;
        }

        log.info(
                "Outbox event published, eventId={}, topic={}",
                event.eventId(),
                event.topic()
        );

        return true;
    }
}