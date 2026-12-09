package bg.trainingcenter.web.dto;

import bg.trainingcenter.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

// Данните от формата за нов потребител (DTO) с правила за проверка (@Valid)
@Getter
@Setter
public class UserForm {

    @NotBlank(message = "Въведете потребителско име")
    @Size(min = 3, max = 50, message = "Между 3 и 50 символа")
    private String username;

    @NotBlank(message = "Въведете парола")
    @Size(min = 6, max = 100, message = "Поне 6 символа")
    private String password;

    @NotBlank(message = "Въведете име")
    @Size(max = 100)
    private String fullName;

    @NotBlank(message = "Въведете e-mail")
    @Email(message = "Невалиден e-mail")
    private String email;

    @Size(max = 20)
    private String phone;

    @NotNull(message = "Изберете роля")
    private Role role;
}