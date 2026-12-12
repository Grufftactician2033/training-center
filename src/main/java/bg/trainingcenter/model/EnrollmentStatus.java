package bg.trainingcenter.model;

// Състояние на записването на курсист в група
public enum EnrollmentStatus {
    ACTIVE("Активен"),
    COMPLETED("Завършил"),
    DROPPED("Отказал се");

    private final String label;

    EnrollmentStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}