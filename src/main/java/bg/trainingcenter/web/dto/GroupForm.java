package bg.trainingcenter.web.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

// Данните от формата за нова група
@Getter
@Setter
public class GroupForm {

    @NotBlank(message = "Въведете име")
    @Size(max = 100)
    private String name;

    @NotNull(message = "Изберете курс")
    private Long courseId;

    @NotNull(message = "Изберете преподавател")
    private Long lecturerId;

    @NotNull(message = "Изберете зала")
    private Long roomId;

    @NotNull(message = "Изберете начална дата")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    @NotNull(message = "Изберете крайна дата")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;

    @NotNull(message = "Въведете максимален брой курсисти")
    @Min(value = 1, message = "Поне 1 курсист")
    private Integer maxStudents;
}