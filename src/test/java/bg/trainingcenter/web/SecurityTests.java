package bg.trainingcenter.web;

import bg.trainingcenter.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Функционални тестове: кой какво може да отваря
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityTests {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;

    @Test
    void anonymousIsRedirectedToLogin() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void seededAdminCanLogIn() throws Exception {
        mockMvc.perform(formLogin().user("admin").password("admin123"))
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mockMvc.perform(formLogin().user("admin").password("wrong"))
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    @WithMockUser(username = "maria", roles = "ORGANIZER")
    void homePageShowsRoleInBulgarian() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Организатор")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminSeesUserList() throws Exception {
        mockMvc.perform(get("/admin/users"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("admin")));
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCannotOpenAdminPages() throws Exception {
        mockMvc.perform(get("/admin/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCreatesLecturer() throws Exception {
        mockMvc.perform(post("/admin/users").with(csrf())
                        .param("role", "LECTURER")
                        .param("username", "ivanov")
                        .param("password", "secret123")
                        .param("fullName", "Иван Иванов")
                        .param("email", "ivanov@example.com"))
                .andExpect(redirectedUrl("/admin/users"));
        assertTrue(userRepository.findByUsername("ivanov").isPresent());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void invalidFormShowsErrors() throws Exception {
        mockMvc.perform(post("/admin/users").with(csrf())
                        .param("role", "LECTURER")
                        .param("username", "x")
                        .param("password", "1")
                        .param("fullName", "")
                        .param("email", "not-an-email"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("userForm", "username", "password", "fullName", "email"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCannotCreateAnotherAdmin() throws Exception {
        mockMvc.perform(post("/admin/users").with(csrf())
                        .param("role", "ADMIN")
                        .param("username", "hacker")
                        .param("password", "secret123")
                        .param("fullName", "Х")
                        .param("email", "h@example.com"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("userForm", "role"));
    }
}