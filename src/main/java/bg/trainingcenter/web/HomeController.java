package bg.trainingcenter.web;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private static final Logger log = LogManager.getLogger(HomeController.class);

    @GetMapping("/")
    public String home(Model model, Authentication authentication) {
        log.info("Отворена е началната страница от {}", authentication.getName());
        model.addAttribute("message", "Системата „Учебен център“ работи!");
        model.addAttribute("role", roleLabel(authentication));
        return "home";
    }

    // Превръща ROLE_ADMIN и т.н. в текст на български
    private String roleLabel(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> switch (a) {
                    case "ROLE_ADMIN" -> "Администратор";
                    case "ROLE_ORGANIZER" -> "Организатор";
                    case "ROLE_LECTURER" -> "Преподавател";
                    case "ROLE_STUDENT" -> "Курсист";
                    default -> a;
                })
                .findFirst()
                .orElse("");
    }
}