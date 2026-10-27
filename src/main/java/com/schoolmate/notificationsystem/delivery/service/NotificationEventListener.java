package com.schoolmate.notificationsystem.delivery.service;

import com.schoolmate.notificationsystem.delivery.event.EmailVerificationRequestedEvent;
import com.schoolmate.notificationsystem.delivery.event.PasswordResetRequestedEvent;
import com.schoolmate.notificationsystem.delivery.event.SchoolWelcomeEvent;
import com.schoolmate.notificationsystem.delivery.event.StudentAbsentEvent;
import com.schoolmate.notificationsystem.delivery.event.StudentEnrolledEvent;
import com.schoolmate.notificationsystem.email.service.EmailService;
import com.schoolmate.notificationsystem.sms.service.SmsService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.util.HtmlUtils;

/**
 * Sends notifications asynchronously only after the triggering transaction has committed.
 * Offloaded to a dedicated background worker thread pool so user request latency remains minimal (<50ms)
 * and third-party delays never hold database connections or block callers.
 */
@Component
public class NotificationEventListener {

    private final SmsService smsService;
    private final EmailService emailService;
    private final boolean smsEnabled;

    public NotificationEventListener(SmsService smsService, EmailService emailService,
                                     @Value("${app.sms.enabled:false}") boolean smsEnabled) {
        this.smsService = smsService;
        this.emailService = emailService;
        this.smsEnabled = smsEnabled;
    }

    @Async("notificationExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStudentEnrolled(StudentEnrolledEvent event) {
        if (hasText(event.guardianEmail())) {
            emailService.send(event.guardianEmail(), event.guardianName(), "Student enrolled on Schoolmate",
                    "<p>Hi " + escape(event.guardianName()) + ", "
                            + escape(event.studentFullName()) + " has been enrolled on Schoolmate.</p>");
        }
        if (smsEnabled && hasText(event.guardianPhone())) {
            smsService.send(event.guardianPhone(),
                    "Hi " + event.guardianName() + ", " + event.studentFullName() + " has been enrolled on Schoolmate.");
        }
    }

    @Async("notificationExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStudentAbsent(StudentAbsentEvent event) {
        if (hasText(event.guardianEmail())) {
            emailService.send(event.guardianEmail(), event.studentFullName(), "Attendance update from Schoolmate",
                    "<p>" + escape(event.studentFullName()) + " was marked absent on "
                            + event.date() + ".</p>");
        }
        if (smsEnabled && hasText(event.guardianPhone())) {
            smsService.send(event.guardianPhone(),
                    event.studentFullName() + " was marked absent today (" + event.date() + ").");
        }
    }

    @Async("notificationExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSchoolWelcome(SchoolWelcomeEvent event) {
        emailService.send(event.adminEmail(), event.adminFullName(), "Welcome to Schoolmate",
                "<p>Hi " + event.adminFullName() + ", your school <b>" + event.schoolName() + "</b> is set up on Schoolmate. "
                        + "You have a " + event.trialDays() + "-day free trial once you verify your email — "
                        + "check for a separate message with your verification code.</p>");
    }

    @Async("notificationExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onEmailVerificationRequested(EmailVerificationRequestedEvent event) {
        emailService.send(event.email(), event.fullName(), "Verify your Schoolmate email",
                "<p>Hi " + event.fullName() + ", your verification code is:</p>"
                        + "<p style=\"font-size:24px;font-weight:bold;letter-spacing:4px;\">" + event.code() + "</p>"
                        + "<p>This code expires in 15 minutes. If you didn't request this, you can ignore this email.</p>");
    }

    @Async("notificationExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPasswordResetRequested(PasswordResetRequestedEvent event) {
        emailService.send(event.email(), event.fullName(), "Reset your Schoolmate password",
                "<p>Hi " + event.fullName() + ", your password reset code is:</p>"
                        + "<p style=\"font-size:24px;font-weight:bold;letter-spacing:4px;\">" + event.code() + "</p>"
                        + "<p>This code expires in 15 minutes. If you didn't request this, you can safely ignore this email — "
                        + "your password will not be changed.</p>");
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String escape(String value) {
        return value == null ? "" : HtmlUtils.htmlEscape(value);
    }
}
