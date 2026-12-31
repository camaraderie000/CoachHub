package com.coachhub.user.event;

import com.coachhub.contracts.event.CoachVerifiedEvent;
import com.coachhub.contracts.event.EventEnvelope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CoachVerifiedEventHandler {

    private static final Logger log =
            LoggerFactory.getLogger(CoachVerifiedEventHandler.class);

    private static final String CONSUMER_NAME =
            "user-service.coach-verified";

    private final ProcessedEventRepository processedEventRepository;

    private final CoachVerificationNoticeRepository noticeRepository;

    public CoachVerifiedEventHandler(
            ProcessedEventRepository processedEventRepository,
            CoachVerificationNoticeRepository noticeRepository
    ) {
        this.processedEventRepository = processedEventRepository;
        this.noticeRepository = noticeRepository;
    }

    @Transactional
    public void handle(
            EventEnvelope<CoachVerifiedEvent> event
    ) {

        boolean registered = processedEventRepository.tryRegister(
                CONSUMER_NAME,
                event.eventId()
        );

        if (!registered) {

            log.info(
                    "Duplicate coach verification event ignored, eventId={}",
                    event.eventId()
            );

            return;
        }

        CoachVerifiedEvent data = event.data();

        noticeRepository.create(
                event.eventId(),
                data.coachId(),
                data.userId()
        );
    }
}