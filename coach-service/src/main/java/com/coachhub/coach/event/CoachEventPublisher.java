package com.coachhub.coach.event;

import com.coachhub.coach.outbox.OutboxWriter;
import com.coachhub.contracts.event.CoachVerifiedEvent;
import com.coachhub.contracts.event.EventEnvelope;
import com.coachhub.contracts.event.EventTopics;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.UUID;

@Service
public class CoachEventPublisher {

    private final OutboxWriter outboxWriter;

    private final Clock clock;

    public CoachEventPublisher(
            OutboxWriter outboxWriter,
            Clock clock
    ) {
        this.outboxWriter = outboxWriter;
        this.clock = clock;
    }

    public UUID coachVerified(
            UUID coachId,
            UUID userId,
            String requestId
    ) {

        CoachVerifiedEvent data = new CoachVerifiedEvent(
                coachId,
                userId
        );

        EventEnvelope<CoachVerifiedEvent> event =
                EventEnvelope.create(
                        EventTopics.COACH_VERIFIED,
                        clock.instant(),
                        requestId,
                        data
                );

        outboxWriter.save(
                coachId.toString(),
                event
        );

        return event.eventId();
    }
}