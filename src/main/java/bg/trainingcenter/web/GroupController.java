package bg.trainingcenter.web;

import bg.trainingcenter.ai.RiskService;
import bg.trainingcenter.model.GroupStatus;
import bg.trainingcenter.model.StudyGroup;
import bg.trainingcenter.service.CatalogService;
import bg.trainingcenter.service.CertificateService;
import bg.trainingcenter.service.EnrollmentService;
import bg.trainingcenter.service.GroupService;
import bg.trainingcenter.web.dto.GroupForm;
import bg.trainingcenter.web.dto.SessionForm;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// Учебни групи и график на занятията
@Controller
@RequestMapping("/manage/groups")
public class GroupController {

    private final GroupService groupService;
    private final CatalogService catalogService;
    private final EnrollmentService enrollmentService;
    private final CertificateService certificateService;
    private final RiskService riskService;

    public GroupController(GroupService groupService, CatalogService catalogService,
                           EnrollmentService enrollmentService, CertificateService certificateService,
                           RiskService riskService) {
        this.groupService = groupService;
        this.catalogService = catalogService;
        this.enrollmentService = enrollmentService;
        this.certificateService = certificateService;
        this.riskService = riskService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("groups", groupService.findAll());
        return "manage/groups";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("groupForm", new GroupForm());
        addChoices(model);
        return "manage/group-form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("groupForm") GroupForm form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirect) {
        if (!bindingResult.hasErrors()) {
            try {
                StudyGroup group = groupService.createGroup(form);
                redirect.addFlashAttribute("success", "Групата е създадена");
                return "redirect:/manage/groups/" + group.getId();
            } catch (IllegalArgumentException e) {
                bindingResult.reject("group.invalid", e.getMessage());
            }
        }
        addChoices(model);
        return "manage/group-form";
    }

    @GetMapping("/{id}")
    public String details(@PathVariable Long id, Model model) {
        if (!model.containsAttribute("sessionForm")) {
            model.addAttribute("sessionForm", new SessionForm());
        }
        model.addAttribute("group", groupService.getGroup(id));
        model.addAttribute("sessions", groupService.findSessions(id));
        model.addAttribute("studentCount", groupService.countStudents(id));
        // „Приключила“ не е в списъка: за нея има отделен бутон
        model.addAttribute("statuses", java.util.List.of(GroupStatus.PLANNED, GroupStatus.ACTIVE));
        model.addAttribute("enrollments", enrollmentService.infoForGroup(id));
        model.addAttribute("certificates", certificateService.byEnrollmentForGroup(id));
        // AI прогноза за риск от отпадане (само за активните курсисти)
        model.addAttribute("risks", riskService.forGroup(id));
        return "manage/group-detail";
    }

    @PostMapping("/{id}/status")
    public String changeStatus(@PathVariable Long id, @RequestParam GroupStatus status,
                               RedirectAttributes redirect) {
        try {
            groupService.changeStatus(id, status);
            redirect.addFlashAttribute("success", "Статусът е променен");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/manage/groups/" + id;
    }

    @PostMapping("/{id}/sessions")
    public String addSession(@PathVariable Long id,
                             @Valid @ModelAttribute("sessionForm") SessionForm form,
                             BindingResult bindingResult,
                             Model model,
                             RedirectAttributes redirect) {
        if (!bindingResult.hasErrors()) {
            try {
                groupService.addSession(id, form);
                redirect.addFlashAttribute("success", "Занятието е добавено");
                return "redirect:/manage/groups/" + id;
            } catch (IllegalArgumentException e) {
                bindingResult.reject("session.invalid", e.getMessage());
            }
        }
        // Показваме пак страницата на групата, заедно с грешките във формата
        return details(id, model);
    }

    @PostMapping("/{id}/sessions/{sessionId}/delete")
    public String deleteSession(@PathVariable Long id, @PathVariable Long sessionId,
                                RedirectAttributes redirect) {
        groupService.deleteSession(id, sessionId);
        redirect.addFlashAttribute("success", "Занятието е изтрито");
        return "redirect:/manage/groups/" + id;
    }

    // Падащите менюта във формата за група
    private void addChoices(Model model) {
        model.addAttribute("courses", catalogService.findAllCourses());
        model.addAttribute("rooms", catalogService.findAllRooms());
        model.addAttribute("lecturers", groupService.findLecturers());
    }
}