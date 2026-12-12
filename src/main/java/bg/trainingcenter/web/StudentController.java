package bg.trainingcenter.web;

import bg.trainingcenter.service.EnrollmentService;
import bg.trainingcenter.service.UserService;
import bg.trainingcenter.web.dto.StudentForm;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

// Курсисти: регистрация, записване в групи и плащания (за организатор и админ)
@Controller
@RequestMapping("/manage/students")
public class StudentController {

    private final UserService userService;
    private final EnrollmentService enrollmentService;

    public StudentController(UserService userService, EnrollmentService enrollmentService) {
        this.userService = userService;
        this.enrollmentService = enrollmentService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("students", enrollmentService.findStudents());
        return "manage/students";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("studentForm", new StudentForm());
        return "manage/student-form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("studentForm") StudentForm form,
                         BindingResult bindingResult,
                         RedirectAttributes redirect) {
        if (!bindingResult.hasErrors()) {
            try {
                Long id = userService.createStudent(form).getId();
                redirect.addFlashAttribute("success", "Курсистът е регистриран");
                return "redirect:/manage/students/" + id;
            } catch (IllegalArgumentException e) {
                bindingResult.reject("duplicate", e.getMessage());
            }
        }
        return "manage/student-form";
    }

    // Страницата на един курсист: записвания, суми, плащания
    @GetMapping("/{id}")
    public String details(@PathVariable Long id, Model model) {
        model.addAttribute("student", enrollmentService.getStudent(id));
        model.addAttribute("enrollments", enrollmentService.infoForStudent(id));
        model.addAttribute("groups", enrollmentService.findOpenGroups());
        return "manage/student-detail";
    }

    @PostMapping("/{id}/enroll")
    public String enroll(@PathVariable Long id,
                         @RequestParam(required = false) Long groupId,
                         RedirectAttributes redirect) {
        try {
            if (groupId == null) {
                throw new IllegalArgumentException("Изберете група");
            }
            enrollmentService.enroll(id, groupId);
            redirect.addFlashAttribute("success", "Курсистът е записан");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/manage/students/" + id;
    }

    @PostMapping("/{id}/enrollments/{enrollmentId}/payments")
    public String pay(@PathVariable Long id,
                      @PathVariable Long enrollmentId,
                      @RequestParam(required = false) BigDecimal amount,
                      @RequestParam(required = false) String note,
                      RedirectAttributes redirect) {
        try {
            enrollmentService.addPayment(enrollmentId, amount, note);
            redirect.addFlashAttribute("success", "Плащането е записано");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/manage/students/" + id;
    }

    @PostMapping("/{id}/enrollments/{enrollmentId}/drop")
    public String drop(@PathVariable Long id, @PathVariable Long enrollmentId,
                       RedirectAttributes redirect) {
        enrollmentService.drop(enrollmentId);
        redirect.addFlashAttribute("success", "Записването е прекратено");
        return "redirect:/manage/students/" + id;
    }
}