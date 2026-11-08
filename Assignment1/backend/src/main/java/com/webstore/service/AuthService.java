package com.webstore.service;

import com.webstore.domain.Client;
import com.webstore.domain.Role;
import com.webstore.domain.User;
import com.webstore.dto.AuthResponse;
import com.webstore.dto.LoginRequest;
import com.webstore.dto.RegisterRequest;
import com.webstore.dto.UserResponse;
import com.webstore.exception.ApiException;
import com.webstore.repository.ClientRepository;
import com.webstore.repository.RoleRepository;
import com.webstore.repository.UserRepository;
import com.webstore.security.CurrentUser;
import com.webstore.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final ClientRepository clientRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CurrentUser currentUser;

    public AuthService(UserRepository userRepository, RoleRepository roleRepository, ClientRepository clientRepository,
                       PasswordEncoder passwordEncoder, JwtService jwtService, CurrentUser currentUser) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.clientRepository = clientRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.currentUser = currentUser;
    }

    public AuthResponse login(LoginRequest request) {
        // Same error for an unknown user and a wrong password, so usernames cannot be probed.
        User user = userRepository.findByUsername(request.username().trim())
                .filter(u -> passwordEncoder.matches(request.password(), u.getPassword()))
                .orElseThrow(() -> ApiException.unauthorized("Invalid username or password"));
        if (!user.isEnabled()) {
            throw ApiException.forbidden("This account has been disabled");
        }
        return tokenFor(user);
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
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
        user.setRole(roleRepository.findByName(Role.CUSTOMER)
                .orElseThrow(() -> new IllegalStateException("CUSTOMER role is missing")));
        userRepository.save(user);

        Client client = new Client();
        client.setUser(user);
        client.setFirstName(request.firstName().trim());
        client.setLastName(request.lastName().trim());
        client.setEmail(email);
        client.setPhone(request.phone());
        client.setAddress(request.address());
        client.setCity(request.city());
        client.setPostalCode(request.postalCode());
        client.setCountry(request.country());
        clientRepository.save(client);

        return tokenFor(user);
    }

    public UserResponse me() {
        return userRepository.findById(currentUser.id())
                .map(UserResponse::from)
                .orElseThrow(() -> ApiException.unauthorized("User no longer exists"));
    }

    private AuthResponse tokenFor(User user) {
        return new AuthResponse(jwtService.generateToken(user), "Bearer", jwtService.getExpirationSeconds(),
                UserResponse.from(user));
    }
}
