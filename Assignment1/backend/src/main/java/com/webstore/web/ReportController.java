package com.webstore.web;

import com.webstore.dto.EarningsReport;
import com.webstore.dto.ReportHistoryResponse;
import com.webstore.dto.SummaryReport;
import com.webstore.dto.TopProductsReport;
import com.webstore.security.Authorities;
import com.webstore.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize(Authorities.ADMIN_OR_ADVANCED)
@Tag(name = "Reports", description = "ADMIN and ADVANCED_USER only")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/earnings")
    @Operation(summary = "Daily or monthly earnings from confirmed, shipped and delivered orders")
    public EarningsReport earnings(
            @RequestParam(defaultValue = "daily") String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.earnings(period, from, to);
    }

    @GetMapping("/top-products")
    @Operation(summary = "Top-selling products by units sold")
    public TopProductsReport topProducts(
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.topProducts(limit, from, to);
    }

    @GetMapping("/summary")
    @Operation(summary = "Store overview: revenue, orders by status, low-stock products")
    public SummaryReport summary() {
        return reportService.summary();
    }

    @GetMapping("/history")
    @Operation(summary = "Previously generated reports stored in the reports table")
    public List<ReportHistoryResponse> history() {
        return reportService.history();
    }

    @GetMapping("/history/{id}")
    @Operation(summary = "A stored report including its JSON data")
    public ReportHistoryResponse historyEntry(@PathVariable Long id) {
        return reportService.historyEntry(id);
    }
}
