package com.careride.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String mailHost;
    private final String from;

    public EmailService(ObjectProvider<JavaMailSender> mailSenderProvider,
                        @Value("${spring.mail.host:}") String mailHost,
                        @Value("${app.mail.from:}") String from) {
        this.mailSenderProvider = mailSenderProvider;
        this.mailHost = mailHost;
        this.from = from;
    }

    public void sendPasswordResetOtp(String to, String otp, long expiryMinutes) {
        String body = """
                Hello,

                We received a request to reset your CareRide password.
                Your password reset OTP is: %s

                This code expires in %d minutes. If you did not request a password reset, you can ignore this email.

                — CareRide
                """.formatted(otp, expiryMinutes);

        JavaMailSender mailSender = isConfigured() ? mailSenderProvider.getIfAvailable() : null;
        if (mailSender == null) {
            log.warn("Mail is not configured. Password reset OTP for {} is {} (valid for {} minutes).",
                    to, otp, expiryMinutes);
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject("Your CareRide password reset code");
            message.setText(body);
            mailSender.send(message);
            log.info("Password reset OTP email sent to {}", to);
        } catch (MailException ex) {
            log.error("Unable to send password reset OTP email to {}. OTP: {}", to, otp, ex);
        }
    }

    private boolean isConfigured() {
        return mailHost != null && !mailHost.isBlank() && from != null && !from.isBlank();
    }
}
