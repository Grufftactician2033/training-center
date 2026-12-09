package bg.trainingcenter.web;

import bg.trainingcenter.service.UserService;
import bg.trainingcenter.web.dto.UserForm;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// Страници на администратора за управление на потребители
@Controller
@RequestMapping("/admin/users")
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("users", userService.findAll());
        return "admin/users";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("userForm", new UserForm());
        model.addAttribute("roles", userService.rolesAdminCanCreate());
        return "admin/user-form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("userForm") UserForm form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (form.getRole() != null && !userService.rolesAdminCanCreate().contains(form.getRole())) {
            bindingResult.rejectValue("role", "role.notAllowed", "Тази роля не може да се създава тук");
        }
        if (!bindingResult.hasErrors()) {
            try {
                userService.create(form);
                redirectAttributes.addFlashAttribute("success", "Потребителят е създаден");
                return "redirect:/admin/users";
            } catch (IllegalArgumentException e) {
                bindingResult.reject("duplicate", e.getMessage());
            }
        }
        model.addAttribute("roles", userService.rolesAdminCanCreate());
        return "admin/user-form";
    }
}