package com.coachhub.user.event;

import com.coachhub.user.mail.EmailSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;

@Component
@Profile("local")
public class CoachVerificationNoticeDispatcher {

    private static final Logger log = LoggerFactory.getLogger(CoachVerificationNoticeDispatcher.class);
    private static final int BATCH_SIZE = 10;

    private final CoachVerificationNoticeRepository noticeRepository;
    private final EmailSender emailSender;
    private final TransactionTemplate transactionTemplate;

    public CoachVerificationNoticeDispatcher(
            CoachVerificationNoticeRepository noticeRepository,
            EmailSender emailSender,
            TransactionTemplate transactionTemplate
    ) {
        this.noticeRepository = noticeRepository;
        this.emailSender = emailSender;
        this.transactionTemplate = transactionTemplate;
    }

    @Scheduled(fixedDelayString = "${app.notifications.poll-interval-ms:3000}")
    public void dispatchPendingNotifications() {
        for (int index = 0; index < BATCH_SIZE; index++) {
            try {
                Boolean processed = transactionTemplate.execute(transaction -> dispatchOne());
                if (!Boolean.TRUE.equals(processed)) {
                    return;
                }
            } catch (RuntimeException exception) {
                log.warn("Failed to process coach verification notification, errorType={}",
                        exception.getClass().getSimpleName());
                return;
            }
        }
    }

    private boolean dispatchOne() {
        Optional<CoachVerificationNotice> candidate = noticeRepository.findNextForUpdate();
        if (candidate.isEmpty()) {
            return false;
        }

        CoachVerificationNotice notice = candidate.get();
        emailSender.sendCoachVerifiedNotification(notice.email());
        noticeRepository.markSent(notice.eventId());
        return true;
    }
}
