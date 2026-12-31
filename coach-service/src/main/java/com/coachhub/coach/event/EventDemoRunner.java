package com.coachhub.coach.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

@Component
@Profile("event-demo")
public class EventDemoRunner implements ApplicationRunner {

    private static final Logger log =
            LoggerFactory.getLogger(EventDemoRunner.class);

    private static final UUID DEMO_COACH_ID =
            UUID.fromString(
                    "82929bd7-c066-4473-a004-df28c74b69a3"
            );

    private static final UUID DEMO_USER_ID =
            UUID.fromString(
                    "b99766ee-ea39-413c-b5de-74669aa33f93"
            );

    private final CoachEventPublisher eventPublisher;

    private final TransactionTemplate transactionTemplate;

    public EventDemoRunner(
            CoachEventPublisher eventPublisher,
            TransactionTemplate transactionTemplate
    ) {
        this.eventPublisher = eventPublisher;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {

        UUID eventId = transactionTemplate.execute(
                transaction -> eventPublisher.coachVerified(
                        DEMO_COACH_ID,
                        DEMO_USER_ID,
                        "demo-" + UUID.randomUUID()
                )
        );

        log.info(
                "Demo coach verification event created, eventId={}",
                eventId
        );
    }
}