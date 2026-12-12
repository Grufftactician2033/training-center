package bg.trainingcenter.ai;

import bg.trainingcenter.model.*;
import bg.trainingcenter.repository.*;
import bg.trainingcenter.service.EnrollmentService;
import bg.trainingcenter.service.NotificationService;
import bg.trainingcenter.service.TeachingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Тестове за AI прогнозата (етап 8)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RiskTests {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private RiskService riskService;
    @Autowired
    private TeachingService teachingService;
    @Autowired
    private EnrollmentService enrollmentService;
    @Autowired
    private NotificationService notificationService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private CourseRepository courseRepository;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private StudyGroupRepository groupRepository;
    @Autowired
    private ClassSessionRepository sessionRepository;

    private StudyGroup group;
    private Enrollment good;   // идва на всичко и е платил
    private Enrollment risky;  // не идва и не е платил

    @BeforeEach
    void setUp() {
        User lecturer = newUser("test_lect8", Role.LECTURER);
        User goodStudent = newUser("test_stud8a", Role.STUDENT);
        User riskyStudent = newUser("test_stud8b", Role.STUDENT);

        Course course = new Course();
        course.setName("Тестов курс 8");
        course.setLevel(CourseLevel.BEGINNER);
        course.setHours(20);
        course.setPrice(new BigDecimal("200.00"));
        courseRepository.save(course);

        Room room = new Room();
        room.setName("Тестова зала 8");
        room.setCapacity(10);
        roomRepository.save(room);

        group = new StudyGroup();
        group.setName("Тестова група 8");
        group.setCourse(course);
        group.setLecturer(lecturer);
        group.setRoom(room);
        group.setStartDate(LocalDate.of(2027, 2, 1));
        group.setEndDate(LocalDate.of(2027, 4, 1));
        group.setMaxStudents(10);
        group.setStatus(GroupStatus.ACTIVE);
        groupRepository.save(group);

        good = enrollmentService.enroll(goodStudent.getId(), group.getId());
        enrollmentService.addPayment(good.getId(), new BigDecimal("200.00"), null);
        risky = enrollmentService.enroll(riskyStudent.getId(), group.getId());

        // Две занятия: добрият курсист присъства, рисковият - не
        for (int day = 2; day <= 3; day++) {
            ClassSession session = new ClassSession();
            session.setGroup(group);
            session.setStartTime(LocalDateTime.of(2027, 2, day, 18, 0));
            session.setEndTime(LocalDateTime.of(2027, 2, day, 21, 0));
            sessionRepository.save(session);
            teachingService.saveAttendance(group.getId(), session.getId(), "test_lect8", List.of(good.getId()));
        }
    }

    @Test
    void modelIsTrainedAndAccurate() {
        ModelInfo info = riskService.retrain();
        assertEquals(200, info.starterSamples());
        assertTrue(info.testAccuracy() > 0.7, "точност " + info.testAccuracy());
        // Повече присъствия -> по-малък риск, затова теглото е отрицателно
        assertTrue(info.weights()[0] < 0);
    }

    @Test
    void riskyStudentHasHigherRisk() {
        RiskInfo goodRisk = riskService.predict(good);
        RiskInfo riskyRisk = riskService.predict(risky);

        assertTrue(riskyRisk.probability() > goodRisk.probability());
        assertTrue(riskyRisk.isHigh());
        assertEquals("Нисък", goodRisk.level());
        assertTrue(riskyRisk.reasons().contains("ниски присъствия"));
        assertTrue(riskyRisk.reasons().contains("неплатена сума"));
    }

    @Test
    @WithMockUser(roles = "ORGANIZER")
    void organizerSeesRiskInGroup() throws Exception {
        mockMvc.perform(get("/manage/groups/" + group.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Риск (AI)")))
                .andExpect(content().string(containsString("Висок")));
    }

    @Test
    @WithMockUser(username = "test_lect8", roles = "LECTURER")
    void lecturerSeesRiskAndReasons() throws Exception {
        mockMvc.perform(get("/teach/groups/" + group.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("ниски присъствия")));
    }

    @Test
    @WithMockUser(roles = "ORGANIZER")
    void modelPageOpens() throws Exception {
        mockMvc.perform(get("/manage/ai"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("логистична регресия")));
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCannotOpenModelPage() throws Exception {
        mockMvc.perform(get("/manage/ai")).andExpect(status().isForbidden());
    }

    @Test
    void dailyCheckWarnsLecturerOnce() {
        notificationService.runDailyChecks(LocalDate.of(2027, 2, 10));

        List<Notification> alerts = notificationService.forUser("test_lect8").stream()
                .filter(n -> n.getType() == NotificationType.RISK_ALERT).toList();
        assertEquals(1, alerts.size());
        assertTrue(alerts.get(0).getMessage().contains("Тестов test_stud8b"));

        // Втори път не се праща същото предупреждение
        notificationService.runDailyChecks(LocalDate.of(2027, 2, 11));
        assertEquals(1, notificationService.forUser("test_lect8").stream()
                .filter(n -> n.getType() == NotificationType.RISK_ALERT).count());
    }

    private User newUser(String username, Role role) {
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash("x");
        user.setFullName("Тестов " + username);
        user.setEmail(username + "@test.bg");
        user.setRole(role);
        return userRepository.save(user);
    }
}