package com.webstore.web;

import com.webstore.domain.OrderStatus;
import com.webstore.dto.OrderRequest;
import com.webstore.dto.OrderResponse;
import com.webstore.dto.OrderStatusRequest;
import com.webstore.dto.PageResponse;
import com.webstore.security.Authorities;
import com.webstore.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@Tag(name = "Orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Authorities.CUSTOMER)
    @Operation(summary = "Place an order (CUSTOMER). Stock is checked and reserved")
    public OrderResponse place(@Valid @RequestBody OrderRequest request) {
        return orderService.place(request);
    }

    @GetMapping("/my")
    @PreAuthorize(Authorities.CUSTOMER)
    @Operation(summary = "List the current customer's orders (CUSTOMER)")
    public List<OrderResponse> myOrders() {
        return orderService.myOrders();
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize(Authorities.CUSTOMER)
    @Operation(summary = "Cancel one of your own pending orders (CUSTOMER)")
    public OrderResponse cancel(@PathVariable Long id) {
        return orderService.cancelOwn(id);
    }

    @GetMapping
    @PreAuthorize(Authorities.ADMIN_OR_ADVANCED)
    @Operation(summary = "List all orders with filters (ADMIN, ADVANCED_USER)")
    public PageResponse<OrderResponse> list(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(name = "client_id", required = false) Long clientId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(name = "page_size", defaultValue = "20") int pageSize) {
        return orderService.list(status, clientId, from, to, page, pageSize);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an order (owner CUSTOMER, ADMIN, ADVANCED_USER)")
    public OrderResponse get(@PathVariable Long id) {
        return orderService.get(id);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize(Authorities.ADMIN_OR_ADVANCED)
    @Operation(summary = "Change order status (ADMIN, ADVANCED_USER)",
            description = "Allowed: PENDING->CONFIRMED|CANCELLED, CONFIRMED->SHIPPED|CANCELLED, SHIPPED->DELIVERED")
    public OrderResponse updateStatus(@PathVariable Long id, @Valid @RequestBody OrderStatusRequest request) {
        return orderService.updateStatus(id, request.status());
    }
}
