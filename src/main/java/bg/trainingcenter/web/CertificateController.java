package bg.trainingcenter.web;

import bg.trainingcenter.service.CertificateService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// Приключване на група, издаване и преглед на удостоверения
@Controller
public class CertificateController {

    private final CertificateService certificateService;

    public CertificateController(CertificateService certificateService) {
        this.certificateService = certificateService;
    }

    @PostMapping("/manage/groups/{id}/complete")
    public String completeGroup(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            int issued = certificateService.completeGroup(id);
            redirect.addFlashAttribute("success", "Групата е приключена. Издадени удостоверения: " + issued);
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/manage/groups/" + id;
    }

    @PostMapping("/manage/groups/{id}/enrollments/{enrollmentId}/certificate")
    public String issue(@PathVariable Long id, @PathVariable Long enrollmentId, RedirectAttributes redirect) {
        try {
            certificateService.issue(enrollmentId);
            redirect.addFlashAttribute("success", "Удостоверението е издадено");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/manage/groups/" + id;
    }

    // Страница за печат. Достъпът се проверява в CertificateService.getForView
    @GetMapping("/certificates/{id}")
    public String view(@PathVariable Long id, Authentication authentication, Model model) {
        model.addAttribute("certificate", certificateService.getForView(id, authentication));
        return "certificate";
    }
}