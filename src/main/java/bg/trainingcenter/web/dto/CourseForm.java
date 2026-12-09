package bg.trainingcenter.web.dto;

import bg.trainingcenter.model.CourseLevel;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

// Данните от формата за курс
@Getter
@Setter
public class CourseForm {

    private Long id; // празно при нов курс

    @NotBlank(message = "Въведете име")
    @Size(max = 100)
    private String name;

    @NotNull(message = "Изберете ниво")
    private CourseLevel level;

    @NotNull(message = "Въведете хорариум")
    @Min(value = 1, message = "Хорариумът трябва да е поне 1 час")
    private Integer hours;

    @NotNull(message = "Въведете цена")
    @DecimalMin(value = "0.00", message = "Цената не може да е отрицателна")
    private BigDecimal price;

    @Size(max = 1000)
    private String description;
}