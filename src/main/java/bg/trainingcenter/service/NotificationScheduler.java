package bg.trainingcenter.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

// Пуска проверката за известия автоматично всеки ден в 8:00 сутринта.
// cron = "секунди минути часове ден месец ден-от-седмицата"
@Component
public class NotificationScheduler {

    private final NotificationService notificationService;

    public NotificationScheduler(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Scheduled(cron = "0 0 8 * * *")
    public void dailyCheck() {
        notificationService.runDailyChecks(LocalDate.now());
    }
}