package com.webstore.service;

import com.webstore.domain.Order;
import com.webstore.domain.OrderStatus;
import com.webstore.domain.Product;
import com.webstore.domain.Report;
import com.webstore.dto.EarningsEntry;
import com.webstore.dto.EarningsReport;
import com.webstore.dto.ReportHistoryResponse;
import com.webstore.dto.SummaryReport;
import com.webstore.dto.TopProductEntry;
import com.webstore.dto.TopProductsReport;
import com.webstore.exception.ApiException;
import com.webstore.repository.ClientRepository;
import com.webstore.repository.OrderItemRepository;
import com.webstore.repository.OrderRepository;
import com.webstore.repository.ProductRepository;
import com.webstore.repository.ReportRepository;
import com.webstore.security.CurrentUser;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private static final int LOW_STOCK_THRESHOLD = 5;

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final ClientRepository clientRepository;
    private final ReportRepository reportRepository;
    private final StockService stockService;
    private final CurrentUser currentUser;
    private final JsonMapper jsonMapper;

    public ReportService(OrderRepository orderRepository, OrderItemRepository orderItemRepository,
                         ProductRepository productRepository, ClientRepository clientRepository,
                         ReportRepository reportRepository, StockService stockService, CurrentUser currentUser,
                         JsonMapper jsonMapper) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
        this.clientRepository = clientRepository;
        this.reportRepository = reportRepository;
        this.stockService = stockService;
        this.currentUser = currentUser;
        this.jsonMapper = jsonMapper;
    }

    @Transactional
    public EarningsReport earnings(String period, LocalDate from, LocalDate to) {
        boolean monthly = "monthly".equalsIgnoreCase(period);
        if (!monthly && !"daily".equalsIgnoreCase(period)) {
            throw ApiException.badRequest("period must be 'daily' or 'monthly'");
        }
        LocalDate end = to == null ? LocalDate.now() : to;
        LocalDate start = from != null ? from : monthly ? end.minusMonths(11).withDayOfMonth(1) : end.minusDays(29);
        validateRange(start, end);

        // Pre-fill every day or month of the range so periods without sales show up as zero.
        Map<String, long[]> counts = new LinkedHashMap<>();
        Map<String, BigDecimal> revenue = new LinkedHashMap<>();
        if (monthly) {
            for (YearMonth m = YearMonth.from(start); !m.isAfter(YearMonth.from(end)); m = m.plusMonths(1)) {
                counts.put(m.toString(), new long[2]);
                revenue.put(m.toString(), BigDecimal.ZERO);
            }
        } else {
            for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
                counts.put(d.toString(), new long[2]);
                revenue.put(d.toString(), BigDecimal.ZERO);
            }
        }

        // Only confirmed, shipped and delivered orders count as revenue.
        List<Order> orders = orderRepository.findForReport(OrderStatus.SOLD, start.atStartOfDay(),
                end.plusDays(1).atStartOfDay());
        for (Order order : orders) {
            LocalDate date = order.getCreatedAt().toLocalDate();
            String key = monthly ? YearMonth.from(date).toString() : date.toString();
            long[] c = counts.get(key);
            if (c == null) {
                continue;
            }
            c[0]++;
            c[1] += order.getItemCount();
            revenue.merge(key, order.getTotalAmount(), BigDecimal::add);
        }

        List<EarningsEntry> entries = new ArrayList<>();
        long totalOrders = 0;
        long totalItems = 0;
        BigDecimal totalRevenue = BigDecimal.ZERO;
        for (Map.Entry<String, long[]> e : counts.entrySet()) {
            BigDecimal r = revenue.get(e.getKey()).setScale(2, RoundingMode.HALF_UP);
            entries.add(new EarningsEntry(e.getKey(), e.getValue()[0], e.getValue()[1], r));
            totalOrders += e.getValue()[0];
            totalItems += e.getValue()[1];
            totalRevenue = totalRevenue.add(r);
        }
        BigDecimal average = totalOrders == 0 ? BigDecimal.ZERO.setScale(2)
                : totalRevenue.divide(BigDecimal.valueOf(totalOrders), 2, RoundingMode.HALF_UP);

        EarningsReport report = new EarningsReport(monthly ? "monthly" : "daily", start, end, totalOrders, totalItems,
                totalRevenue.setScale(2, RoundingMode.HALF_UP), average, entries);
        save(monthly ? "EARNINGS_MONTHLY" : "EARNINGS_DAILY", "from=" + start + "&to=" + end, report);
        return report;
    }

    @Transactional
    public TopProductsReport topProducts(int limit, LocalDate from, LocalDate to) {
        if (limit < 1 || limit > 100) {
            throw ApiException.badRequest("limit must be between 1 and 100");
        }
        LocalDate end = to == null ? LocalDate.now() : to;
        LocalDate start = from == null ? end.minusDays(29) : from;
        validateRange(start, end);
        List<TopProductEntry> products = orderItemRepository.topProducts(OrderStatus.SOLD, start.atStartOfDay(),
                end.plusDays(1).atStartOfDay(), PageRequest.of(0, limit));
        TopProductsReport report = new TopProductsReport(start, end, limit, products);
        save("TOP_PRODUCTS", "from=" + start + "&to=" + end + "&limit=" + limit, report);
        return report;
    }

    public SummaryReport summary() {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        long totalOrders = 0;
        for (OrderStatus status : OrderStatus.values()) {
            long count = orderRepository.countByStatus(status);
            byStatus.put(status.name(), count);
            totalOrders += count;
        }
        BigDecimal revenue = orderRepository.findForReport(OrderStatus.SOLD, LocalDate.of(1970, 1, 1).atStartOfDay(),
                        LocalDate.now().plusDays(1).atStartOfDay()).stream()
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        List<Product> products = productRepository.findByActiveTrue();
        Map<Long, ProductStock> stock = stockService.levelsOf(products);
        // Low stock is checked per size and color: a product can be sold out in M / Black but not in L / Black.
        List<SummaryReport.LowStockEntry> lowStock = products.stream()
                .flatMap(p -> stock.get(p.getId()).variants().stream()
                        .filter(v -> v.level().availableQuantity() <= LOW_STOCK_THRESHOLD)
                        .map(v -> new SummaryReport.LowStockEntry(p.getId(), p.getName(), p.getSku(),
                                v.variant().getSize().getName(), v.variant().getColor().getName(),
                                v.level().availableQuantity())))
                .sorted(Comparator.comparingLong(SummaryReport.LowStockEntry::availableQuantity))
                .toList();

        return new SummaryReport(revenue, totalOrders, byStatus, products.size(), clientRepository.count(), lowStock);
    }

    public List<ReportHistoryResponse> history() {
        return reportRepository.findTop50ByOrderByGeneratedAtDesc().stream()
                .map(r -> ReportHistoryResponse.from(r, false))
                .toList();
    }

    public ReportHistoryResponse historyEntry(Long id) {
        return reportRepository.findById(id)
                .map(r -> ReportHistoryResponse.from(r, true))
                .orElseThrow(() -> ApiException.notFound("Report " + id + " not found"));
    }

    private void validateRange(LocalDate start, LocalDate end) {
        if (start.isAfter(end)) {
            throw ApiException.badRequest("from cannot be after to");
        }
        if (start.isBefore(end.minusYears(5))) {
            throw ApiException.badRequest("The date range cannot exceed 5 years");
        }
    }

    /** Stores every generated report in the reports table so it can be reviewed later via /api/reports/history. */
    private void save(String type, String parameters, Object payload) {
        reportRepository.save(new Report(type, parameters, currentUser.username(), jsonMapper.writeValueAsString(payload)));
    }
}
