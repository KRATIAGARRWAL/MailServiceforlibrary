package com.emailservice.controller;

import com.emailservice.service.ReminderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ReminderController {

    private final ReminderService reminderService;

    @GetMapping("/trigger-reminders")
    public String triggerReminders() {
        reminderService.runReminders();
        return "Reminders triggered manually.";
    }
}
