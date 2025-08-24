package com.emailservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class MailService {
    private final JavaMailSender mailSender;

    public void sendEmail(String to, String subject, String text) {
        if (to == null || to.isBlank()) {
            log.warn("No email to send to for reminder");
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("kratia461@gmail.com");
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
    }
}
