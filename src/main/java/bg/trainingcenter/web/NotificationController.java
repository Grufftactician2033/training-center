package bg.trainingcenter.web;

import bg.trainingcenter.model.Notification;
import bg.trainingcenter.service.NotificationService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

// Известия за влезлия потребител
@Controller
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    // Показва известията; новите са маркирани, след което стават прочетени
    @GetMapping("/notifications")
    public String list(Authentication authentication, Model model) {
        List<Notification> notifications = notificationService.forUser(authentication.getName());
        model.addAttribute("notifications", notifications);
        notificationService.markAllRead(authentication.getName());
        // Списъкът вече е зареден, затова на страницата новите още се виждат като нови,
        // а в менюто броячът е нула
        model.addAttribute("unreadCount", 0L);
        return "notifications";
    }

    // Бутон за организатора: пуска ежедневната проверка веднага (удобно за демонстрация)
    @PostMapping("/manage/notifications/run")
    public String runNow(RedirectAttributes redirect) {
        int created = notificationService.runDailyChecks(LocalDate.now());
        redirect.addFlashAttribute("success", "Проверката е направена. Нови известия: " + created);
        return "redirect:/notifications";
    }
}