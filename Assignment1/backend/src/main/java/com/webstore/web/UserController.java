package com.webstore.web;

import com.webstore.dto.RoleResponse;
import com.webstore.dto.UserCreateRequest;
import com.webstore.dto.UserResponse;
import com.webstore.dto.UserUpdateRequest;
import com.webstore.security.Authorities;
import com.webstore.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@PreAuthorize(Authorities.ADMIN)
@Tag(name = "Users & Roles", description = "ADMIN only")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/api/users")
    @Operation(summary = "List users, optionally filtered by role")
    public List<UserResponse> list(@RequestParam(required = false) String role) {
        return userService.list(role);
    }

    @GetMapping("/api/users/{id}")
    @Operation(summary = "Get a user")
    public UserResponse get(@PathVariable Long id) {
        return userService.get(id);
    }

    @PostMapping("/api/users")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a user with a role")
    public UserResponse create(@Valid @RequestBody UserCreateRequest request) {
        return userService.create(request);
    }

    @PutMapping("/api/users/{id}")
    @Operation(summary = "Update email, password or enabled flag (the role cannot be changed)")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request) {
        return userService.update(id, request);
    }

    @DeleteMapping("/api/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a user without orders")
    public void delete(@PathVariable Long id) {
        userService.delete(id);
    }

    @GetMapping("/api/roles")
    @Operation(summary = "List available roles")
    public List<RoleResponse> roles() {
        return userService.roles();
    }
}
