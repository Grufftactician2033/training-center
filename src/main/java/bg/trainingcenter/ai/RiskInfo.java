package bg.trainingcenter.ai;

// Прогнозата за един курсист: вероятност за отпадане, ниво и причини
public record RiskInfo(double probability, String reasons) {

    public static final double HIGH = 0.6;
    public static final double MEDIUM = 0.3;

    public long percent() {
        return Math.round(probability * 100);
    }

    public boolean isHigh() {
        return probability >= HIGH;
    }

    public String level() {
        if (probability >= HIGH) {
            return "Висок";
        }
        return probability >= MEDIUM ? "Среден" : "Нисък";
    }

    // Цвят на етикета в Bootstrap: червено, жълто или зелено
    public String css() {
        if (probability >= HIGH) {
            return "bg-danger";
        }
        return probability >= MEDIUM ? "bg-warning text-dark" : "bg-success";
    }
}