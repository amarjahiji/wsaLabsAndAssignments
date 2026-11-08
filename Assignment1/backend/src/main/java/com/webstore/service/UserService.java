package com.webstore.service;

import com.webstore.domain.Client;
import com.webstore.domain.Role;
import com.webstore.domain.User;
import com.webstore.dto.RoleResponse;
import com.webstore.dto.UserCreateRequest;
import com.webstore.dto.UserResponse;
import com.webstore.dto.UserUpdateRequest;
import com.webstore.exception.ApiException;
import com.webstore.repository.ClientRepository;
import com.webstore.repository.OrderRepository;
import com.webstore.repository.RoleRepository;
import com.webstore.repository.UserRepository;
import com.webstore.security.CurrentUser;
import java.util.List;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final ClientRepository clientRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;

    public UserService(UserRepository userRepository, RoleRepository roleRepository, ClientRepository clientRepository,
                       OrderRepository orderRepository, PasswordEncoder passwordEncoder, CurrentUser currentUser) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.clientRepository = clientRepository;
        this.orderRepository = orderRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUser = currentUser;
    }

    public List<UserResponse> list(String role) {
        List<User> users = role == null || role.isBlank()
                ? userRepository.findAllByOrderByIdAsc()
                : userRepository.findByRoleNameOrderByIdAsc(role.trim().toUpperCase());
        return users.stream().map(UserResponse::from).toList();
    }

    public UserResponse get(Long id) {
        return UserResponse.from(find(id));
    }

    public List<RoleResponse> roles() {
        return roleRepository.findAll().stream().map(RoleResponse::from).toList();
    }

    @Transactional
    public UserResponse create(UserCreateRequest request) {
        String username = request.username().trim();
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByUsername(username)) {
            throw ApiException.conflict("Username '" + username + "' is already taken");
        }
        if (userRepository.existsByEmail(email)) {
            throw ApiException.conflict("Email '" + email + "' is already registered");
        }
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(findRole(request.role()));
        userRepository.save(user);
        if (Role.CUSTOMER.equals(user.getRole().getName())) {
            Client client = new Client();
            client.setUser(user);
            client.setFirstName(username);
            client.setLastName("-");
            client.setEmail(email);
            clientRepository.save(client);
        }
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse update(Long id, UserUpdateRequest request) {
        User user = find(id);
        // An admin cannot demote or disable their own account, so they cannot lock themselves out.
        boolean self = user.getId().equals(currentUser.id());
        if (request.email() != null) {
            String email = request.email().trim().toLowerCase();
            if (userRepository.existsByEmailAndIdNot(email, id)) {
                throw ApiException.conflict("Email '" + email + "' is already registered");
            }
            user.setEmail(email);
        }
        if (request.password() != null) {
            user.setPassword(passwordEncoder.encode(request.password()));
        }
        if (request.role() != null) {
            Role role = findRole(request.role());
            if (self && !Role.ADMIN.equals(role.getName())) {
                throw ApiException.badRequest("You cannot remove your own admin role");
            }
            boolean wasCustomer = Role.CUSTOMER.equals(user.getRole().getName());
            boolean isCustomer = Role.CUSTOMER.equals(role.getName());
            if (wasCustomer != isCustomer) {
                throw ApiException.badRequest("Customer accounts cannot be converted to staff accounts or vice versa");
            }
            user.setRole(role);
        }
        if (request.enabled() != null) {
            if (self && !request.enabled()) {
                throw ApiException.badRequest("You cannot disable your own account");
            }
            user.setEnabled(request.enabled());
        }
        return UserResponse.from(user);
    }

    @Transactional
    public void delete(Long id) {
        User user = find(id);
        if (user.getId().equals(currentUser.id())) {
            throw ApiException.badRequest("You cannot delete your own account");
        }
        Optional<Client> client = clientRepository.findByUserId(id);
        if (client.isPresent()) {
            if (orderRepository.existsByClientId(client.get().getId())) {
                throw ApiException.conflict("This user has orders and cannot be deleted; disable the account instead");
            }
            clientRepository.delete(client.get());
        }
        userRepository.delete(user);
    }

    private Role findRole(String name) {
        return roleRepository.findByName(name.trim().toUpperCase())
                .orElseThrow(() -> ApiException.badRequest("Unknown role '" + name
                        + "'. Use ADMIN, ADVANCED_USER, SIMPLE_USER or CUSTOMER"));
    }

    private User find(Long id) {
        return userRepository.findById(id).orElseThrow(() -> ApiException.notFound("User " + id + " not found"));
    }
}
