package bg.trainingcenter.model;

// Ниво на курса. label е текстът, който се показва на екрана
public enum CourseLevel {
    BEGINNER("Начално"),
    INTERMEDIATE("Средно"),
    ADVANCED("Напреднало");

    private final String label;

    CourseLevel(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}