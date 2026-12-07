package bg.trainingcenter.web;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private static final Logger log = LogManager.getLogger(HomeController.class);

    @GetMapping("/")
    public String home(Model model) {
        log.info("Отворена е началната страница");
        model.addAttribute("message", "Системата „Учебен център“ работи!");
        return "home";
    }
}