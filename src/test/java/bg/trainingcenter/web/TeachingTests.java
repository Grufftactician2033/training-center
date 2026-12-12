package bg.trainingcenter.web;

import bg.trainingcenter.model.*;
import bg.trainingcenter.repository.*;
import bg.trainingcenter.service.EnrollmentService;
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

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Тестове за присъствия и изпити (етап 6)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TeachingTests {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private TeachingService teachingService;
    @Autowired
    private EnrollmentService enrollmentService;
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
    @Autowired
    private ExamRepository examRepository;

    private StudyGroup group;
    private ClassSession session;
    private Enrollment enrollment;

    // Преди всеки тест: преподавател test_lect6 с група, едно занятие и един записан курсист
    @BeforeEach
    void setUp() {
        User lecturer = newUser("test_lect6", Role.LECTURER);
        User student = newUser("test_stud6", Role.STUDENT);

        Course course = new Course();
        course.setName("Тестов курс 6");
        course.setLevel(CourseLevel.BEGINNER);
        course.setHours(20);
        course.setPrice(new BigDecimal("200.00"));
        courseRepository.save(course);

        Room room = new Room();
        room.setName("Тестова зала 6");
        room.setCapacity(10);
        roomRepository.save(room);

        group = new StudyGroup();
        group.setName("Тестова група 6");
        group.setCourse(course);
        group.setLecturer(lecturer);
        group.setRoom(room);
        group.setStartDate(LocalDate.of(2027, 2, 1));
        group.setEndDate(LocalDate.of(2027, 4, 1));
        group.setMaxStudents(10);
        groupRepository.save(group);

        session = new ClassSession();
        session.setGroup(group);
        session.setStartTime(LocalDateTime.of(2027, 2, 2, 18, 0));
        session.setEndTime(LocalDateTime.of(2027, 2, 2, 21, 0));
        sessionRepository.save(session);

        enrollment = enrollmentService.enroll(student.getId(), group.getId());
    }

    @Test
    @WithMockUser(username = "test_lect6", roles = "LECTURER")
    void lecturerSeesOwnGroups() throws Exception {
        mockMvc.perform(get("/teach/groups"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Тестова група 6")));
    }

    @Test
    @WithMockUser(username = "test_other_lecturer", roles = "LECTURER")
    void otherLecturerCannotOpenGroup() throws Exception {
        mockMvc.perform(get("/teach/groups/" + group.getId()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ORGANIZER")
    void organizerCannotUseTeacherPages() throws Exception {
        mockMvc.perform(get("/teach/groups")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "test_lect6", roles = "LECTURER")
    void attendanceIsSavedAndUpdated() throws Exception {
        String url = "/teach/groups/" + group.getId() + "/sessions/" + session.getId();
        mockMvc.perform(post(url).with(csrf()).param("presentIds", enrollment.getId().toString()))
                .andExpect(status().is3xxRedirection());
        assertEquals("1 / 1", teachingService.attendanceText(enrollment.getId()));

        // Второ записване без отметки: курсистът става отсъстващ, а не се добавя нов ред
        mockMvc.perform(post(url).with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertEquals("0 / 1", teachingService.attendanceText(enrollment.getId()));
        assertEquals(0.0, teachingService.attendanceRate(enrollment.getId()));
    }

    @Test
    @WithMockUser(username = "test_lect6", roles = "LECTURER")
    void lecturerCreatesExamAndEntersResults() throws Exception {
        mockMvc.perform(post("/teach/groups/" + group.getId() + "/exams").with(csrf())
                        .param("title", "Тестов изпит")
                        .param("examDate", "2027-03-01")
                        .param("maxPoints", "20"))
                .andExpect(flash().attribute("success", "Изпитът е създаден"));
        Exam exam = examRepository.findByGroupIdOrderByExamDate(group.getId()).get(0);

        mockMvc.perform(post("/teach/groups/" + group.getId() + "/exams/" + exam.getId()).with(csrf())
                        .param("points_" + enrollment.getId(), "15"))
                .andExpect(flash().attribute("success", "Резултатите са записани"));

        assertEquals(0, new BigDecimal("15").compareTo(
                teachingService.pointsByEnrollment(exam.getId()).get(enrollment.getId())));
        assertEquals(0.75, teachingService.averageScore(enrollment.getId()), 0.001);
    }

    @Test
    void pointsAboveMaximumAreRejected() {
        Exam exam = teachingService.createExam(group.getId(), "test_lect6", "Тестов изпит", LocalDate.of(2027, 3, 1), 20);
        assertThrows(IllegalArgumentException.class, () -> teachingService.saveResults(
                group.getId(), exam.getId(), "test_lect6",
                java.util.Map.of(enrollment.getId(), new BigDecimal("25"))));
    }

    @Test
    @WithMockUser(username = "test_stud6", roles = "STUDENT")
    void studentSeesAttendanceAndResults() throws Exception {
        teachingService.saveAttendance(group.getId(), session.getId(), "test_lect6", java.util.List.of(enrollment.getId()));
        Exam exam = teachingService.createExam(group.getId(), "test_lect6", "Тестов изпит", LocalDate.of(2027, 3, 1), 20);
        teachingService.saveResults(group.getId(), exam.getId(), "test_lect6",
                java.util.Map.of(enrollment.getId(), new BigDecimal("18")));

        mockMvc.perform(get("/my/courses"))
                .andExpect(content().string(containsString("1 / 1")))
                .andExpect(content().string(containsString("Тестов изпит: 18.0 / 20")));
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