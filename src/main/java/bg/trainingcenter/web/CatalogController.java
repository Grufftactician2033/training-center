package bg.trainingcenter.web;

import bg.trainingcenter.service.CatalogService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// Дисциплини и зали: списък и добавяне на една страница
@Controller
@RequestMapping("/manage")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/disciplines")
    public String disciplines(Model model) {
        model.addAttribute("disciplines", catalogService.findAllDisciplines());
        return "manage/disciplines";
    }

    @PostMapping("/disciplines")
    public String addDiscipline(@RequestParam String name, RedirectAttributes redirect) {
        try {
            catalogService.createDiscipline(name);
            redirect.addFlashAttribute("success", "Дисциплината е добавена");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/manage/disciplines";
    }

    @GetMapping("/rooms")
    public String rooms(Model model) {
        model.addAttribute("rooms", catalogService.findAllRooms());
        return "manage/rooms";
    }

    @PostMapping("/rooms")
    public String addRoom(@RequestParam String name,
                          @RequestParam(required = false) Integer capacity,
                          RedirectAttributes redirect) {
        try {
            catalogService.createRoom(name, capacity);
            redirect.addFlashAttribute("success", "Залата е добавена");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/manage/rooms";
    }
}