package com.emailservice.service;
import com.emailservice.DTO.IssueRecordDTO;
import com.emailservice.DTO.UserDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Service
@Slf4j
public class ReminderService {

    private final RestTemplate restTemplate;
    private final TokenService tokenService;

    private final String issuerecordsUrl;
    private final MailService mailService;

    public ReminderService(RestTemplateBuilder builder,
                           TokenService tokenService,
                           MailService mailService,
                           @Value("${elibrary.issuerecords.url}") String issuerecordsUrl) {
        this.restTemplate = builder.build();
        this.tokenService = tokenService;
        this.mailService = mailService;
        this.issuerecordsUrl = issuerecordsUrl;
    }


    @Scheduled(cron = "0 0 10 * * ?") // every day 10:00
    public void runReminders() {
        try {
            List<IssueRecordDTO> records = fetchIssueRecords();
            if (records == null || records.isEmpty()) {
                log.info("No issue records returned");
                return;
            }

            LocalDate today = LocalDate.now();

            System.out.println(records);

            for (IssueRecordDTO r : records) {
                if (Boolean.TRUE.equals(r.getIsReturned())) continue;

                LocalDate due = r.getDueDate();
                if (due == null) continue;

                long daysUntilDue = ChronoUnit.DAYS.between(today, due);
                long daysOverdue = ChronoUnit.DAYS.between(due, today);

                boolean shouldSend = false;
                if (daysUntilDue == 3) shouldSend = true; // 3 days before
                else if (daysOverdue > 0) shouldSend = true; // every 2 days after due

                if (shouldSend) {

                    UserDTO user = fetchUserEmail(r.getUserId()); // implement if needed
                    String body = buildBody(r, daysUntilDue, daysOverdue, user);

                    if(user.getEmail()==null){
                        throw  new RuntimeException("Email cant be empty");
                    }
                    mailService.sendEmail(user.getEmail(), "Library Reminder", body);
                    log.info("Sent reminder for IssueRecord {} to {}", r.getId(), user);
                }
            }
        } catch (Exception ex) {
            log.error("Reminders failed", ex);
        }
    }

    private List<IssueRecordDTO> fetchIssueRecords() {
        String token = tokenService.getToken();
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        ResponseEntity<IssueRecordDTO[]> resp = restTemplate.exchange(
                issuerecordsUrl, HttpMethod.GET, entity, IssueRecordDTO[].class);

        if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
            log.warn("Failed fetching issue records: {}", resp.getStatusCode());
            return Collections.emptyList();
        }
        return Arrays.asList(resp.getBody());
    }

    private String buildBody(IssueRecordDTO r, long daysUntilDue, long daysOverdue, UserDTO user) {
        if (daysOverdue > 0) {
            // Overdue case
            double finePerDay = 10.0; // example value — adjust from config if needed
            double currentFine = daysOverdue * finePerDay;

            return String.format(
                    "Dear %s,\n\n" +
                            "Our records show that your borrowed book (Issue ID: %d) was due on %s, and is now %d day%s overdue.\n" +
                            "Your current fine is ₹%.2f, and it may increase with further delay.\n" +
                            "We kindly request you to return the book at your earliest convenience.\n\n" +
                            "Thank you for your cooperation,\nE-Library",
                   user.getName()!= null ? user.getName() : "User", // falls back if null
                    r.getId(),
                    r.getDueDate(),
                    daysOverdue,
                    daysOverdue > 1 ? "s" : "",
                    currentFine
            );

        } else {
            // Due soon or on time case
            return String.format(
                    "Dear %s,\n\n" +
                            "This is a friendly reminder that your borrowed book (Issue ID: %d) is due on %s.\n" +
                            "Please return it on time to avoid any fines.\n\n" +
                            "Thank you for using our library services,\nE-Library",
                    user.getName()!= null ?user.getName() : "User",
                    r.getId(),
                    r.getDueDate()
            );
        }
    }




    private UserDTO fetchUserEmail(Long userId) {
        try {
            String token = tokenService.getToken(); // get fresh token
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(token);

            HttpEntity<Void> entity = new HttpEntity<>(headers);

            // Build URL for the user endpoint — adjust if your base URL is different
            String url = "http://localhost:8080/users/" + userId;

            ResponseEntity<UserDTO> resp = restTemplate.exchange(
                    url, HttpMethod.GET, entity, UserDTO.class);

            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                return resp.getBody(); // Assuming UserDTO has getEmail()
            } else {
                log.warn("Failed to fetch email for user {}: {}", userId, resp.getStatusCode());
                return null;
            }
        } catch (Exception ex) {
            log.error("Error fetching email for user {}", userId, ex);
            return null;
        }
    }

}

