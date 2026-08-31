package com.schoolmate.notification;

import com.schoolmate.notification.event.SchoolWelcomeEvent;
import com.schoolmate.notification.event.StudentAbsentEvent;
import com.schoolmate.notification.event.StudentEnrolledEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Sends SMS/email only after the triggering transaction has committed. Sending inline inside a
 * {@code @Transactional} service method would hold a DB connection for the full duration of a
 * slow external HTTP call (Termii/ZeptoMail) — under load, with a small connection pool, that's
 * how you exhaust the pool over a third-party API being slow instead of your own database.
 */
@Component
public class NotificationEventListener {

    private final SmsService smsService;
    private final EmailService emailService;

    public NotificationEventListener(SmsService smsService, EmailService emailService) {
        this.smsService = smsService;
        this.emailService = emailService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStudentEnrolled(StudentEnrolledEvent event) {
        if (event.guardianPhone() == null) {
            return;
        }
        smsService.send(event.guardianPhone(),
                "Hi " + event.guardianName() + ", " + event.studentFullName() + " has been enrolled on Schoolmate.");
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStudentAbsent(StudentAbsentEvent event) {
        if (event.guardianPhone() == null) {
            return;
        }
        smsService.send(event.guardianPhone(),
                event.studentFullName() + " was marked absent today (" + event.date() + ").");
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSchoolWelcome(SchoolWelcomeEvent event) {
        emailService.send(event.adminEmail(), event.adminFullName(), "Welcome to Schoolmate",
                "<p>Hi " + event.adminFullName() + ", your school <b>" + event.schoolName() + "</b> is ready on Schoolmate. "
                        + "You have a " + event.trialDays() + "-day free trial with full access.</p>");
    }
}
