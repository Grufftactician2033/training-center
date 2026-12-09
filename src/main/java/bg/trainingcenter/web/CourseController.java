package bg.trainingcenter.web;

import bg.trainingcenter.model.CourseLevel;
import bg.trainingcenter.service.CatalogService;
import bg.trainingcenter.web.dto.CourseForm;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// Курсове: списък, нов, редакция
@Controller
@RequestMapping("/manage/courses")
public class CourseController {

    private final CatalogService catalogService;

    public CourseController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("courses", catalogService.findAllCourses());
        return "manage/courses";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("courseForm", new CourseForm());
        model.addAttribute("levels", CourseLevel.values());
        return "manage/course-form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("courseForm", catalogService.toForm(catalogService.getCourse(id)));
        model.addAttribute("levels", CourseLevel.values());
        return "manage/course-form";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("courseForm") CourseForm form,
                       BindingResult bindingResult,
                       Model model,
                       RedirectAttributes redirect) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("levels", CourseLevel.values());
            return "manage/course-form";
        }
        catalogService.saveCourse(form);
        redirect.addFlashAttribute("success", "Курсът е записан");
        return "redirect:/manage/courses";
    }
}