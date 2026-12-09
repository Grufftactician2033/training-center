package bg.trainingcenter.web;

import bg.trainingcenter.model.*;
import bg.trainingcenter.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Тестове за курсове, зали, групи и график (етап 4)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class GroupManagementTests {

    @Autowired
    private MockMvc mockMvc;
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
    private DisciplineRepository disciplineRepository;

    private User lecturer;
    private Course course;
    private Room room;

    // Изпълнява се преди всеки тест: подготвя преподавател, курс и зала
    @BeforeEach
    void setUp() {
        lecturer = new User();
        lecturer.setUsername("test_lecturer");
        lecturer.setPasswordHash("x");
        lecturer.setFullName("Тест Преподавател");
        lecturer.setEmail("test_lecturer@test.bg");
        lecturer.setRole(Role.LECTURER);
        userRepository.save(lecturer);

        course = new Course();
        course.setName("Тестов курс");
        course.setLevel(CourseLevel.BEGINNER);
        course.setHours(40);
        course.setPrice(new BigDecimal("300.00"));
        courseRepository.save(course);

        room = new Room();
        room.setName("Тестова зала");
        room.setCapacity(10);
        roomRepository.save(room);
    }

    @Test
    @WithMockUser(roles = "ORGANIZER")
    void organizerCreatesCourse() throws Exception {
        mockMvc.perform(post("/manage/courses").with(csrf())
                        .param("name", "Python")
                        .param("level", "INTERMEDIATE")
                        .param("hours", "60")
                        .param("price", "450.50"))
                .andExpect(redirectedUrl("/manage/courses"));
        assertTrue(courseRepository.findAll().stream().anyMatch(c -> c.getName().equals("Python")));
    }

    @Test
    @WithMockUser(roles = "ORGANIZER")
    void invalidCourseShowsErrors() throws Exception {
        mockMvc.perform(post("/manage/courses").with(csrf())
                        .param("name", "")
                        .param("hours", "0")
                        .param("price", "-5"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("courseForm", "name", "level", "hours", "price"));
    }

    @Test
    @WithMockUser(roles = "ORGANIZER")
    void organizerAddsRoomAndDiscipline() throws Exception {
        mockMvc.perform(post("/manage/rooms").with(csrf()).param("name", "Тестова зала 205").param("capacity", "25"))
                .andExpect(redirectedUrl("/manage/rooms"));
        mockMvc.perform(post("/manage/disciplines").with(csrf()).param("name", "Тестови бази данни"))
                .andExpect(redirectedUrl("/manage/disciplines"));
        mockMvc.perform(get("/manage/rooms")).andExpect(content().string(containsString("Тестова зала 205")));
        mockMvc.perform(get("/manage/disciplines")).andExpect(content().string(containsString("Тестови бази данни")));
    }

    @Test
    @WithMockUser(roles = "ORGANIZER")
    void organizerCreatesGroupAndSeesIt() throws Exception {
        mockMvc.perform(post("/manage/groups").with(csrf())
                        .param("name", "G-1")
                        .param("courseId", course.getId().toString())
                        .param("lecturerId", lecturer.getId().toString())
                        .param("roomId", room.getId().toString())
                        .param("startDate", "2027-01-10")
                        .param("endDate", "2027-03-10")
                        .param("maxStudents", "8"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/manage/groups"))
                .andExpect(content().string(containsString("G-1")))
                .andExpect(content().string(containsString("Тест Преподавател")));
    }

    @Test
    @WithMockUser(roles = "ORGANIZER")
    void groupCannotBeBiggerThanRoom() throws Exception {
        mockMvc.perform(post("/manage/groups").with(csrf())
                        .param("name", "G-2")
                        .param("courseId", course.getId().toString())
                        .param("lecturerId", lecturer.getId().toString())
                        .param("roomId", room.getId().toString())
                        .param("startDate", "2027-01-10")
                        .param("endDate", "2027-03-10")
                        .param("maxStudents", "50"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Залата побира най-много 10")));
    }

    @Test
    @WithMockUser(roles = "ORGANIZER")
    void sessionsCannotOverlapInSameRoom() throws Exception {
        StudyGroup group = saveGroup();
        String url = "/manage/groups/" + group.getId() + "/sessions";

        mockMvc.perform(post(url).with(csrf())
                        .param("date", "2027-01-12").param("startTime", "18:00").param("endTime", "21:00"))
                .andExpect(status().is3xxRedirection());
        // Второ занятие 19:00–20:00 същия ден в същата зала -> отказ
        mockMvc.perform(post(url).with(csrf())
                        .param("date", "2027-01-12").param("startTime", "19:00").param("endTime", "20:00"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Залата е заета")));

        assertEquals(1, sessionRepository.findByGroupIdOrderByStartTime(group.getId()).size());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminSetsLecturerDisciplines() throws Exception {
        Discipline java = new Discipline();
        java.setName("Тестова дисциплина Java");
        disciplineRepository.save(java);

        mockMvc.perform(post("/admin/lecturers/" + lecturer.getId()).with(csrf())
                        .param("disciplineIds", java.getId().toString()))
                .andExpect(redirectedUrl("/admin/lecturers"));
        mockMvc.perform(get("/admin/lecturers"))
                .andExpect(content().string(containsString("Тестова дисциплина Java")));
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCannotManageCourses() throws Exception {
        mockMvc.perform(get("/manage/courses")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ORGANIZER")
    void organizerCannotEditLecturerProfiles() throws Exception {
        mockMvc.perform(get("/admin/lecturers")).andExpect(status().isForbidden());
    }

    private StudyGroup saveGroup() {
        StudyGroup group = new StudyGroup();
        group.setName("G-test");
        group.setCourse(course);
        group.setLecturer(lecturer);
        group.setRoom(room);
        group.setStartDate(java.time.LocalDate.of(2027, 1, 10));
        group.setEndDate(java.time.LocalDate.of(2027, 3, 10));
        group.setMaxStudents(8);
        return groupRepository.save(group);
    }
}