package com.donxfood.api.controller;

import com.donxfood.api.dto.response.ReportResponse;
import com.donxfood.api.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/daily/{restaurantId}")
    public ResponseEntity<ReportResponse> getDailyReport(
            @PathVariable Long restaurantId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(reportService.getDailyReport(restaurantId, date));
    }

    @GetMapping("/weekly/{restaurantId}")
    public ResponseEntity<ReportResponse> getWeeklyReport(
            @PathVariable Long restaurantId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate) {
        return ResponseEntity.ok(reportService.getWeeklyReport(restaurantId, startDate));
    }

    @GetMapping("/monthly/{restaurantId}")
    public ResponseEntity<ReportResponse> getMonthlyReport(
            @PathVariable Long restaurantId,
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(reportService.getMonthlyReport(restaurantId, year, month));
    }
}
