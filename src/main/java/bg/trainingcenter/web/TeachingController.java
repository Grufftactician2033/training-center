package bg.trainingcenter.web;

import bg.trainingcenter.ai.RiskService;
import bg.trainingcenter.model.Enrollment;
import bg.trainingcenter.model.StudyGroup;
import bg.trainingcenter.service.TeachingService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Страниците на преподавателя: неговите групи, присъствия, изпити
@Controller
@RequestMapping("/teach/groups")
public class TeachingController {

    private final TeachingService teachingService;
    private final RiskService riskService;

    public TeachingController(TeachingService teachingService, RiskService riskService) {
        this.teachingService = teachingService;
        this.riskService = riskService;
    }

    @GetMapping
    public String myGroups(Authentication auth, Model model) {
        model.addAttribute("groups", teachingService.myGroups(auth.getName()));
        return "teach/groups";
    }

    // Една група: курсисти с присъствия, занятия, изпити
    @GetMapping("/{id}")
    public String group(@PathVariable Long id, Authentication auth, Model model) {
        StudyGroup group = teachingService.getMyGroup(id, auth.getName());
        List<Enrollment> enrollments = teachingService.activeEnrollments(id);
        Map<Long, String> attendance = new HashMap<>();
        for (Enrollment e : enrollments) {
            attendance.put(e.getId(), teachingService.attendanceText(e.getId()));
        }
        model.addAttribute("group", group);
        model.addAttribute("enrollments", enrollments);
        model.addAttribute("attendance", attendance);
        model.addAttribute("sessions", teachingService.sessions(id));
        model.addAttribute("exams", teachingService.exams(id));
        model.addAttribute("risks", riskService.forGroup(id));
        return "teach/group";
    }

    // ---------- Присъствия ----------

    @GetMapping("/{id}/sessions/{sessionId}")
    public String attendanceForm(@PathVariable Long id, @PathVariable Long sessionId,
                                 Authentication auth, Model model) {
        model.addAttribute("group", teachingService.getMyGroup(id, auth.getName()));
        model.addAttribute("classSession", teachingService.getSession(id, sessionId));
        model.addAttribute("enrollments", teachingService.activeEnrollments(id));
        model.addAttribute("presentIds", teachingService.presentIds(sessionId));
        return "teach/attendance";
    }

    @PostMapping("/{id}/sessions/{sessionId}")
    public String saveAttendance(@PathVariable Long id, @PathVariable Long sessionId,
                                 @RequestParam(required = false) List<Long> presentIds,
                                 Authentication auth, RedirectAttributes redirect) {
        teachingService.saveAttendance(id, sessionId, auth.getName(), presentIds);
        redirect.addFlashAttribute("success", "Присъствията са записани");
        return "redirect:/teach/groups/" + id;
    }

    // ---------- Изпити ----------

    @PostMapping("/{id}/exams")
    public String createExam(@PathVariable Long id,
                             @RequestParam(required = false) String title,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate examDate,
                             @RequestParam(required = false) Integer maxPoints,
                             Authentication auth, RedirectAttributes redirect) {
        try {
            teachingService.createExam(id, auth.getName(), title, examDate, maxPoints);
            redirect.addFlashAttribute("success", "Изпитът е създаден");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/teach/groups/" + id;
    }

    @GetMapping("/{id}/exams/{examId}")
    public String resultsForm(@PathVariable Long id, @PathVariable Long examId,
                              Authentication auth, Model model) {
        model.addAttribute("group", teachingService.getMyGroup(id, auth.getName()));
        model.addAttribute("exam", teachingService.getExam(id, examId));
        model.addAttribute("enrollments", teachingService.activeEnrollments(id));
        model.addAttribute("points", teachingService.pointsByEnrollment(examId));
        return "teach/results";
    }

    // Полетата във формата се казват points_<номер на записване>, например points_15.
    // @RequestParam Map взима всички полета от формата наведнъж.
    @PostMapping("/{id}/exams/{examId}")
    public String saveResults(@PathVariable Long id, @PathVariable Long examId,
                              @RequestParam Map<String, String> form,
                              Authentication auth, RedirectAttributes redirect) {
        Map<Long, BigDecimal> points = new HashMap<>();
        try {
            for (Map.Entry<String, String> field : form.entrySet()) {
                if (field.getKey().startsWith("points_") && !field.getValue().isBlank()) {
                    Long enrollmentId = Long.valueOf(field.getKey().substring("points_".length()));
                    points.put(enrollmentId, new BigDecimal(field.getValue().trim().replace(',', '.')));
                }
            }
            teachingService.saveResults(id, examId, auth.getName(), points);
            redirect.addFlashAttribute("success", "Резултатите са записани");
            return "redirect:/teach/groups/" + id;
        } catch (NumberFormatException e) {
            redirect.addFlashAttribute("error", "Въведете точките като число, например 17.5");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/teach/groups/" + id + "/exams/" + examId;
    }
}