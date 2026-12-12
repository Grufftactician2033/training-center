package bg.trainingcenter.web;

import bg.trainingcenter.ai.RiskService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// Страница с информация за AI модела и бутон за ново обучение
@Controller
public class AiController {

    private final RiskService riskService;

    public AiController(RiskService riskService) {
        this.riskService = riskService;
    }

    @GetMapping("/manage/ai")
    public String info(Model model) {
        model.addAttribute("info", riskService.getModelInfo());
        model.addAttribute("featureNames", RiskService.FEATURE_NAMES);
        return "manage/ai";
    }

    // Обучава модела наново, например след като са приключили нови групи
    @PostMapping("/manage/ai/retrain")
    public String retrain(RedirectAttributes redirect) {
        riskService.retrain();
        redirect.addFlashAttribute("success", "Моделът е обучен наново");
        return "redirect:/manage/ai";
    }
}