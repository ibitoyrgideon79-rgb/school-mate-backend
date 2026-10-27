package com.schoolmate.notificationsystem.delivery.service;

import com.schoolmate.notificationsystem.delivery.event.EmailVerificationRequestedEvent;
import com.schoolmate.notificationsystem.delivery.event.PasswordResetRequestedEvent;
import com.schoolmate.notificationsystem.delivery.event.SchoolWelcomeEvent;
import com.schoolmate.notificationsystem.delivery.event.StudentAbsentEvent;
import com.schoolmate.notificationsystem.delivery.event.StudentEnrolledEvent;
import com.schoolmate.notificationsystem.email.service.EmailService;
import com.schoolmate.notificationsystem.sms.service.SmsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationEventListenerTest {

    @Mock
    private SmsService smsService;
    @Mock
    private EmailService emailService;

    private NotificationEventListener listener;

    @BeforeEach
    void setUp() {
        listener = new NotificationEventListener(smsService, emailService, false);
    }

    @Test
    void onStudentEnrolled_sendsGuardianEmailAndDoesNotSendSmsByDefault() {
        StudentEnrolledEvent event = new StudentEnrolledEvent(
                "08012345678", "guardian@example.com", "Mr. Obi", "Chidi Obi");
        listener.onStudentEnrolled(event);

        verify(emailService).send(eq("guardian@example.com"), eq("Mr. Obi"),
                eq("Student enrolled on Schoolmate"), contains("Chidi Obi"));
        verifyNoInteractions(smsService);
    }

    @Test
    void onStudentAbsent_sendsGuardianEmailAndDoesNotSendSmsByDefault() {
        StudentAbsentEvent event = new StudentAbsentEvent(
                "08098765432", "guardian@example.com", "Ada Eze", LocalDate.of(2026, 10, 6));
        listener.onStudentAbsent(event);

        verify(emailService).send(eq("guardian@example.com"), eq("Ada Eze"),
                eq("Attendance update from Schoolmate"), contains("Ada Eze"));
        verifyNoInteractions(smsService);
    }

    @Test
    void onStudentEnrolled_sendsSmsWhenExplicitlyEnabled() {
        NotificationEventListener smsEnabledListener = new NotificationEventListener(smsService, emailService, true);
        StudentEnrolledEvent event = new StudentEnrolledEvent(
                "08012345678", null, "Mr. Obi", "Chidi Obi");

        smsEnabledListener.onStudentEnrolled(event);

        verify(smsService).send(eq("08012345678"), contains("Chidi Obi"));
        verifyNoInteractions(emailService);
    }

    @Test
    void onSchoolWelcome_dispatchesEmail() {
        SchoolWelcomeEvent event = new SchoolWelcomeEvent("admin@greenwood.sch.ng", "Ada Okafor", "Greenwood College", 14);
        listener.onSchoolWelcome(event);

        verify(emailService).send(eq("admin@greenwood.sch.ng"), eq("Ada Okafor"), eq("Welcome to Schoolmate"), contains("Greenwood College"));
    }

    @Test
    void onEmailVerificationRequested_dispatchesEmailWithCode() {
        EmailVerificationRequestedEvent event = new EmailVerificationRequestedEvent("user@test.ng", "User Test", "849201");
        listener.onEmailVerificationRequested(event);

        verify(emailService).send(eq("user@test.ng"), eq("User Test"), eq("Verify your Schoolmate email"), contains("849201"));
    }

    @Test
    void onPasswordResetRequested_dispatchesEmailWithCode() {
        PasswordResetRequestedEvent event = new PasswordResetRequestedEvent("user@test.ng", "User Test", "123456");
        listener.onPasswordResetRequested(event);

        verify(emailService).send(eq("user@test.ng"), eq("User Test"), eq("Reset your Schoolmate password"), contains("123456"));
    }
}
