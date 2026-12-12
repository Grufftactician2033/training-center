package bg.trainingcenter.model;

// Вид на известието. label е текстът, който се показва на екрана
public enum NotificationType {
    COURSE_STARTING("Наближаващ курс"),
    SCHEDULE_CHANGED("Промяна на график"),
    PAYMENT_DUE("Задължение"),
    RISK_ALERT("Риск от отпадане");

    private final String label;

    NotificationType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}