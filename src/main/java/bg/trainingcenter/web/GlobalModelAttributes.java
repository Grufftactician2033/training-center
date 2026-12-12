package bg.trainingcenter.web;

import bg.trainingcenter.service.NotificationService;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.security.Principal;

// Методите тук се изпълняват преди всеки контролер.
// Така броят непрочетени известия е достъпен в менюто на всяка страница.
@ControllerAdvice
public class GlobalModelAttributes {

    private final NotificationService notificationService;

    public GlobalModelAttributes(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @ModelAttribute("unreadCount")
    public long unreadCount(Principal principal) {
        if (principal == null) {
            return 0; // никой не е влязъл (страницата за вход)
        }
        return notificationService.unreadCount(principal.getName());
    }
}