package bg.trainingcenter.web;

import bg.trainingcenter.model.User;
import bg.trainingcenter.repository.UserRepository;
import bg.trainingcenter.service.EnrollmentService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

// Страници на курсиста за самия него
@Controller
public class MyController {

    private final UserRepository userRepository;
    private final EnrollmentService enrollmentService;

    public MyController(UserRepository userRepository, EnrollmentService enrollmentService) {
        this.userRepository = userRepository;
        this.enrollmentService = enrollmentService;
    }

    // Authentication е влезлият потребител; по името му намираме записа в базата
    @GetMapping("/my/courses")
    public String myCourses(Authentication authentication, Model model) {
        User me = userRepository.findByUsername(authentication.getName()).orElseThrow();
        model.addAttribute("enrollments", enrollmentService.infoForStudent(me.getId()));
        return "my/courses";
    }
}