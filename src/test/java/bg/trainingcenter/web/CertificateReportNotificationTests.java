package bg.trainingcenter.web;

import bg.trainingcenter.model.*;
import bg.trainingcenter.repository.*;
import bg.trainingcenter.service.*;
import bg.trainingcenter.web.dto.SessionForm;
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
import java.time.LocalTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Тестове за удостоверения, справки и известия (етап 7)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CertificateReportNotificationTests {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private CertificateService certificateService;
    @Autowired
    private EnrollmentService enrollmentService;
    @Autowired
    private GroupService groupService;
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

    private StudyGroup group;
    private Enrollment paidEnrollment;   // платил всичко
    private Enrollment owingEnrollment;  // платил само половината

    // Преди всеки тест: група с двама курсисти, единият е платил всичко, другият - половината
    @BeforeEach
    void setUp() {
        User lecturer = newUser("test_lect7", Role.LECTURER);
        User paid = newUser("test_stud7a", Role.STUDENT);
        User owing = newUser("test_stud7b", Role.STUDENT);

        Course course = new Course();
        course.setName("Тестов курс 7");
        course.setLevel(CourseLevel.BEGINNER);
        course.setHours(30);
        course.setPrice(new BigDecimal("100.00"));
        courseRepository.save(course);

        Room room = new Room();
        room.setName("Тестова зала 7");
        room.setCapacity(10);
        roomRepository.save(room);

        group = new StudyGroup();
        group.setName("Тестова група 7");
        group.setCourse(course);
        group.setLecturer(lecturer);
        group.setRoom(room);
        group.setStartDate(LocalDate.of(2027, 3, 1));
        group.setEndDate(LocalDate.of(2027, 5, 1));
        group.setMaxStudents(10);
        groupRepository.save(group);

        paidEnrollment = enrollmentService.enroll(paid.getId(), group.getId());
        enrollmentService.addPayment(paidEnrollment.getId(), new BigDecimal("100.00"), null);
        owingEnrollment = enrollmentService.enroll(owing.getId(), group.getId());
        enrollmentService.addPayment(owingEnrollment.getId(), new BigDecimal("50.00"), null);
    }

    // ---------- Удостоверения ----------

    @Test
    void completingGroupIssuesCertificateOnlyWhenPaid() {
        int issued = certificateService.completeGroup(group.getId());

        assertEquals(1, issued);
        assertEquals(GroupStatus.COMPLETED, group.getStatus());
        assertEquals(EnrollmentStatus.COMPLETED, paidEnrollment.getStatus());
        assertEquals(EnrollmentStatus.COMPLETED, owingEnrollment.getStatus());
        assertTrue(certificateService.byEnrollmentForGroup(group.getId()).containsKey(paidEnrollment.getId()));
        assertFalse(certificateService.byEnrollmentForGroup(group.getId()).containsKey(owingEnrollment.getId()));
    }

    @Test
    void certificateIsIssuedAfterLatePayment() {
        certificateService.completeGroup(group.getId());
        assertThrows(IllegalArgumentException.class, () -> certificateService.issue(owingEnrollment.getId()));

        enrollmentService.addPayment(owingEnrollment.getId(), new BigDecimal("50.00"), "доплащане");
        Certificate certificate = certificateService.issue(owingEnrollment.getId());
        assertTrue(certificate.getNumber().startsWith("TC-"));

        // Второ удостоверение за същото записване не може
        assertThrows(IllegalArgumentException.class, () -> certificateService.issue(owingEnrollment.getId()));
    }

    @Test
    @WithMockUser(roles = "ORGANIZER")
    void groupCannotBeCompletedFromStatusList() throws Exception {
        mockMvc.perform(post("/manage/groups/" + group.getId() + "/status").with(csrf())
                        .param("status", "COMPLETED"))
                .andExpect(flash().attributeExists("error"));
        assertEquals(GroupStatus.PLANNED, group.getStatus());
    }

    @Test
    @WithMockUser(username = "test_stud7a", roles = "STUDENT")
    void studentOpensOwnCertificate() throws Exception {
        certificateService.completeGroup(group.getId());
        Long id = certificateService.byEnrollmentForGroup(group.getId()).get(paidEnrollment.getId()).getId();

        mockMvc.perform(get("/certificates/" + id))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("УДОСТОВЕРЕНИЕ")))
                .andExpect(content().string(containsString("Тестов test_stud7a")));
    }

    @Test
    @WithMockUser(username = "test_stud7b", roles = "STUDENT")
    void studentCannotOpenOtherCertificate() throws Exception {
        certificateService.completeGroup(group.getId());
        Long id = certificateService.byEnrollmentForGroup(group.getId()).get(paidEnrollment.getId()).getId();

        mockMvc.perform(get("/certificates/" + id)).andExpect(status().isForbidden());
    }

    // ---------- Справки ----------

    @Test
    @WithMockUser(roles = "ORGANIZER")
    void reportsShowGroupsAndPayments() throws Exception {
        mockMvc.perform(get("/manage/reports").param("from", "2027-01-01").param("to", "2027-12-31"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Тестова група 7")))
                .andExpect(content().string(containsString("Тестов test_stud7b")));
    }

    @Test
    @WithMockUser(roles = "ORGANIZER")
    void reportCanBeDownloadedAsCsv() throws Exception {
        mockMvc.perform(get("/manage/reports/groups.csv").param("from", "2027-01-01").param("to", "2027-12-31"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("spravka-groups")))
                .andExpect(content().string(containsString("\"Тестова група 7\";\"Тестов курс 7\"")));
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCannotOpenReports() throws Exception {
        mockMvc.perform(get("/manage/reports")).andExpect(status().isForbidden());
    }

    // ---------- Известия ----------

    @Test
    void addingSessionNotifiesStudentsAndLecturer() {
        SessionForm form = new SessionForm();
        form.setDate(LocalDate.of(2027, 3, 2));
        form.setStartTime(LocalTime.of(18, 0));
        form.setEndTime(LocalTime.of(21, 0));
        groupService.addSession(group.getId(), form);

        for (String username : List.of("test_stud7a", "test_stud7b", "test_lect7")) {
            List<Notification> list = notificationService.forUser(username);
            assertEquals(1, list.size(), username);
            assertEquals(NotificationType.SCHEDULE_CHANGED, list.get(0).getType());
            assertTrue(list.get(0).getMessage().contains("02.03.2027 18:00"));
        }
    }

    @Test
    void dailyCheckSendsEachNotificationOnlyOnce() {
        // Три дни преди началото на групата
        notificationService.runDailyChecks(LocalDate.of(2027, 2, 26));

        List<NotificationType> types = notificationService.forUser("test_stud7b").stream()
                .map(Notification::getType).toList();
        assertTrue(types.contains(NotificationType.COURSE_STARTING));
        assertTrue(types.contains(NotificationType.PAYMENT_DUE));
        // Платилият курсист няма известие за задължение
        assertFalse(notificationService.forUser("test_stud7a").stream()
                .anyMatch(n -> n.getType() == NotificationType.PAYMENT_DUE));

        // Втората проверка в същия ден не създава нищо ново
        assertEquals(0, notificationService.runDailyChecks(LocalDate.of(2027, 2, 26)));
    }

    @Test
    @WithMockUser(username = "test_stud7b", roles = "STUDENT")
    void notificationsPageShowsMessagesAndMarksThemRead() throws Exception {
        notificationService.runDailyChecks(LocalDate.of(2027, 2, 26));
        assertTrue(notificationService.unreadCount("test_stud7b") > 0);

        mockMvc.perform(get("/notifications"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Имате неплатени 50.00 лв.")));
        assertEquals(0, notificationService.unreadCount("test_stud7b"));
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