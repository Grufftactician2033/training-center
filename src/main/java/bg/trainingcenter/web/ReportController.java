package bg.trainingcenter.web;

import bg.trainingcenter.service.ReportService;
import bg.trainingcenter.service.ReportTable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

// Справки за период (страница и CSV файлове)
@Controller
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/manage/reports")
    public String reports(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                          Model model) {
        LocalDate[] period = period(from, to);
        model.addAttribute("from", period[0]);
        model.addAttribute("to", period[1]);
        model.addAttribute("tables", reportService.all(period[0], period[1]));
        return "reports/reports";
    }

    // Например /manage/reports/payments.csv?from=2026-01-01&to=2026-12-31
    @GetMapping("/manage/reports/{key}.csv")
    public ResponseEntity<byte[]> csv(@PathVariable String key,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate[] period = period(from, to);
        ReportTable table = reportService.build(key, period[0], period[1]);
        // "﻿" (BOM) в началото казва на Excel, че файлът е UTF-8 и кирилицата се вижда правилно
        byte[] body = ("﻿" + reportService.toCsv(table)).getBytes(StandardCharsets.UTF_8);
        String fileName = "spravka-" + key + "-" + period[0] + "-" + period[1] + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(body);
    }

    // Ако не е избран период, показваме текущата и следващата година
    // (групите често са планирани за догодина). Ако датите са разменени, ги обръщаме.
    private LocalDate[] period(LocalDate from, LocalDate to) {
        int year = LocalDate.now().getYear();
        if (from == null) {
            from = LocalDate.of(year, 1, 1);
        }
        if (to == null) {
            to = LocalDate.of(year + 1, 12, 31);
        }
        if (to.isBefore(from)) {
            return new LocalDate[]{to, from};
        }
        return new LocalDate[]{from, to};
    }
}