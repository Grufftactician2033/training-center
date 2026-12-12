package bg.trainingcenter.web;

import bg.trainingcenter.model.*;
import bg.trainingcenter.repository.*;
import bg.trainingcenter.service.EnrollmentService;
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

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Тестове за курсисти, записване и плащания (етап 5)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class EnrollmentTests {

    @Autowired
    private MockMvc mockMvc;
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
    private EnrollmentRepository enrollmentRepository;

    private User student;
    private StudyGroup group;

    // Преди всеки тест: курсист и група с 2 места за курс от 300 лв.
    @BeforeEach
    void setUp() {
        student = newUser("test_student1", Role.STUDENT);
        User lecturer = newUser("test_lecturer5", Role.LECTURER);

        Course course = new Course();
        course.setName("Тестов курс 5");
        course.setLevel(CourseLevel.BEGINNER);
        course.setHours(20);
        course.setPrice(new BigDecimal("300.00"));
        courseRepository.save(course);

        Room room = new Room();
        room.setName("Тестова зала 5");
        room.setCapacity(10);
        roomRepository.save(room);

        group = new StudyGroup();
        group.setName("Тестова група 5");
        group.setCourse(course);
        group.setLecturer(lecturer);
        group.setRoom(room);
        group.setStartDate(LocalDate.of(2027, 2, 1));
        group.setEndDate(LocalDate.of(2027, 4, 1));
        group.setMaxStudents(2);
        groupRepository.save(group);
    }

    @Test
    @WithMockUser(roles = "ORGANIZER")
    void organizerRegistersStudent() throws Exception {
        mockMvc.perform(post("/manage/students").with(csrf())
                        .param("username", "test_new_student")
                        .param("password", "secret123")
                        .param("fullName", "Нов Курсист")
                        .param("email", "test_new_student@test.bg"))
                .andExpect(status().is3xxRedirection());
        User saved = userRepository.findByUsername("test_new_student").orElseThrow();
        assertEquals(Role.STUDENT, saved.getRole());
    }

    @Test
    @WithMockUser(roles = "ORGANIZER")
    void organizerEnrollsStudentInGroup() throws Exception {
        mockMvc.perform(post("/manage/students/" + student.getId() + "/enroll").with(csrf())
                        .param("groupId", group.getId().toString()))
                .andExpect(flash().attribute("success", "Курсистът е записан"));
        assertEquals(1, enrollmentService.countTaken(group.getId()));
    }

    @Test
    void cannotEnrollTwiceInSameGroup() {
        enrollmentService.enroll(student.getId(), group.getId());
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> enrollmentService.enroll(student.getId(), group.getId()));
        assertEquals("Курсистът вече е записан в тази група", e.getMessage());
    }

    @Test
    void fullGroupRejectsStudent() {
        enrollmentService.enroll(newUser("test_s2", Role.STUDENT).getId(), group.getId());
        enrollmentService.enroll(newUser("test_s3", Role.STUDENT).getId(), group.getId());
        // Групата има 2 места и те са заети
        assertThrows(IllegalArgumentException.class,
                () -> enrollmentService.enroll(student.getId(), group.getId()));
    }

    @Test
    void droppedStudentFreesPlace() {
        Enrollment first = enrollmentService.enroll(newUser("test_s2", Role.STUDENT).getId(), group.getId());
        enrollmentService.enroll(newUser("test_s3", Role.STUDENT).getId(), group.getId());
        enrollmentService.drop(first.getId());
        enrollmentService.enroll(student.getId(), group.getId());
        assertEquals(2, enrollmentService.countTaken(group.getId()));
    }

    @Test
    void paymentsReduceDueAndOverpaymentIsRejected() {
        Enrollment enrollment = enrollmentService.enroll(student.getId(), group.getId());
        enrollmentService.addPayment(enrollment.getId(), new BigDecimal("100.00"), "първа вноска");

        var info = enrollmentService.infoForStudent(student.getId()).get(0);
        assertEquals(0, new BigDecimal("100.00").compareTo(info.getPaid()));
        assertEquals(0, new BigDecimal("200.00").compareTo(info.getDue()));

        assertThrows(IllegalArgumentException.class,
                () -> enrollmentService.addPayment(enrollment.getId(), new BigDecimal("250.00"), null));
    }

    @Test
    @WithMockUser(username = "test_student1", roles = "STUDENT")
    void studentSeesOwnCoursesAndDebt() throws Exception {
        Enrollment enrollment = enrollmentService.enroll(student.getId(), group.getId());
        enrollmentService.addPayment(enrollment.getId(), new BigDecimal("50.00"), null);
        mockMvc.perform(get("/my/courses"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Тестов курс 5")))
                .andExpect(content().string(containsString("250.00 лв.")));
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCannotManageStudents() throws Exception {
        mockMvc.perform(get("/manage/students")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ORGANIZER")
    void groupPageListsEnrolledStudents() throws Exception {
        enrollmentService.enroll(student.getId(), group.getId());
        mockMvc.perform(get("/manage/groups/" + group.getId()))
                .andExpect(content().string(containsString("Тестов test_student1")))
                .andExpect(content().string(containsString("1 / 2")));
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