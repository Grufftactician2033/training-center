package bg.trainingcenter.web;

import bg.trainingcenter.model.ExamResult;
import bg.trainingcenter.model.User;
import bg.trainingcenter.repository.UserRepository;
import bg.trainingcenter.service.CertificateService;
import bg.trainingcenter.service.EnrollmentInfo;
import bg.trainingcenter.service.EnrollmentService;
import bg.trainingcenter.service.TeachingService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Страници на курсиста за самия него
@Controller
public class MyController {

    private final UserRepository userRepository;
    private final EnrollmentService enrollmentService;
    private final TeachingService teachingService;
    private final CertificateService certificateService;

    public MyController(UserRepository userRepository, EnrollmentService enrollmentService,
                        TeachingService teachingService, CertificateService certificateService) {
        this.userRepository = userRepository;
        this.enrollmentService = enrollmentService;
        this.teachingService = teachingService;
        this.certificateService = certificateService;
    }

    // Authentication е влезлият потребител; по името му намираме записа в базата
    @GetMapping("/my/courses")
    public String myCourses(Authentication authentication, Model model) {
        User me = userRepository.findByUsername(authentication.getName()).orElseThrow();
        List<EnrollmentInfo> enrollments = enrollmentService.infoForStudent(me.getId());

        // За всяко записване: присъствия ("3 / 4") и резултати от изпити
        Map<Long, String> attendance = new HashMap<>();
        Map<Long, List<ExamResult>> results = new HashMap<>();
        for (EnrollmentInfo info : enrollments) {
            Long id = info.getEnrollment().getId();
            attendance.put(id, teachingService.attendanceText(id));
            results.put(id, teachingService.resultsOf(id));
        }
        model.addAttribute("enrollments", enrollments);
        model.addAttribute("attendance", attendance);
        model.addAttribute("results", results);
        model.addAttribute("certificates", certificateService.byEnrollment(
                enrollments.stream().map(i -> i.getEnrollment().getId()).toList()));
        return "my/courses";
    }
}