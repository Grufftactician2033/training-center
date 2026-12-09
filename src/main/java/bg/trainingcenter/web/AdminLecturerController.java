package bg.trainingcenter.web;

import bg.trainingcenter.service.CatalogService;
import bg.trainingcenter.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

// Профили на преподавателите: какви дисциплини водят
@Controller
@RequestMapping("/admin/lecturers")
public class AdminLecturerController {

    private final UserService userService;
    private final CatalogService catalogService;

    public AdminLecturerController(UserService userService, CatalogService catalogService) {
        this.userService = userService;
        this.catalogService = catalogService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("lecturers", userService.findLecturersWithDisciplines());
        return "admin/lecturers";
    }

    @GetMapping("/{id}")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("lecturer", userService.getLecturer(id));
        model.addAttribute("disciplines", catalogService.findAllDisciplines());
        return "admin/lecturer-form";
    }

    @PostMapping("/{id}")
    public String save(@PathVariable Long id,
                       @RequestParam(required = false) List<Long> disciplineIds,
                       RedirectAttributes redirect) {
        userService.updateDisciplines(id, disciplineIds);
        redirect.addFlashAttribute("success", "Дисциплините са записани");
        return "redirect:/admin/lecturers";
    }
}