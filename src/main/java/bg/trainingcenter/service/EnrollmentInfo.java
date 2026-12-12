package bg.trainingcenter.service;

import bg.trainingcenter.model.Enrollment;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

// Записване + колко струва курсът и колко е платено. Използва се само за показване.
@Getter
@AllArgsConstructor
public class EnrollmentInfo {

    private Enrollment enrollment;
    private BigDecimal price;
    private BigDecimal paid;

    // Колко остава да се плати (никога под 0)
    public BigDecimal getDue() {
        return price.subtract(paid).max(BigDecimal.ZERO);
    }
}