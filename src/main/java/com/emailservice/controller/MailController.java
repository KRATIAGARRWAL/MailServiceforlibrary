package com.emailservice.controller;

import com.emailservice.service.MailService;
import com.emailservice.service.ReminderService;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/mail")
public class MailController {

    private final JavaMailSender mailSender;
    private final MailService mailService;

    @PostMapping("/send")
    public String sendMail(@RequestBody Map<String, String> mailRequest) {
        String to = mailRequest.get("to");
        String subject = mailRequest.get("subject");
        String body = mailRequest.get("body");

        if (to == null || subject == null || body == null) {
            return "Missing required fields";
        }



        mailService.sendEmail(to,subject,body);
        return "Mail sent successfully to " + to;
    }
}

