package bg.trainingcenter.model;

// Състояние на учебната група
public enum GroupStatus {
    PLANNED("Предстояща"),
    ACTIVE("Текуща"),
    COMPLETED("Приключила");

    private final String label;

    GroupStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}