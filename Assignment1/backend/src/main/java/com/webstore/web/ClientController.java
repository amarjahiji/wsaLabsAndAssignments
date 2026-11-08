package com.webstore.web;

import com.webstore.dto.ClientRequest;
import com.webstore.dto.ClientResponse;
import com.webstore.dto.OrderResponse;
import com.webstore.security.Authorities;
import com.webstore.service.ClientService;
import com.webstore.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/clients")
@Tag(name = "Clients")
public class ClientController {

    private final ClientService clientService;
    private final OrderService orderService;

    public ClientController(ClientService clientService, OrderService orderService) {
        this.clientService = clientService;
        this.orderService = orderService;
    }

    @GetMapping("/me")
    @PreAuthorize(Authorities.CUSTOMER)
    @Operation(summary = "Get your own client profile (CUSTOMER)")
    public ClientResponse me() {
        return clientService.me();
    }

    @PutMapping("/me")
    @PreAuthorize(Authorities.CUSTOMER)
    @Operation(summary = "Update your own client profile (CUSTOMER)")
    public ClientResponse updateMe(@Valid @RequestBody ClientRequest request) {
        return clientService.updateMe(request);
    }

    @GetMapping
    @PreAuthorize(Authorities.ADMIN_OR_ADVANCED)
    @Operation(summary = "List / search clients by name or email (ADMIN, ADVANCED_USER)")
    public List<ClientResponse> list(@RequestParam(required = false) String q) {
        return clientService.search(q);
    }

    @GetMapping("/{id}")
    @PreAuthorize(Authorities.ADMIN_OR_ADVANCED)
    @Operation(summary = "Get a client (ADMIN, ADVANCED_USER)")
    public ClientResponse get(@PathVariable Long id) {
        return clientService.get(id);
    }

    @GetMapping("/{id}/orders")
    @PreAuthorize(Authorities.ADMIN_OR_ADVANCED)
    @Operation(summary = "List orders of a client (ADMIN, ADVANCED_USER)")
    public List<OrderResponse> orders(@PathVariable Long id) {
        return orderService.forClient(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize(Authorities.ADMIN)
    @Operation(summary = "Update a client (ADMIN)")
    public ClientResponse update(@PathVariable Long id, @Valid @RequestBody ClientRequest request) {
        return clientService.update(id, request);
    }
}
