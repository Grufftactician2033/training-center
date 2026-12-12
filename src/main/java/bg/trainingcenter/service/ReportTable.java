package bg.trainingcenter.service;

import java.util.List;

// Една справка: заглавие, имена на колоните, редове и кратък извод отдолу.
// record е кратък начин да се напише клас само с данни (полета + гетъри).
public record ReportTable(String key, String title, List<String> headers,
                          List<List<String>> rows, String summary) {
}