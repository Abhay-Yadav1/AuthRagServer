package com.example.ragauthserver.controller;



import com.example.ragauthserver.dto.RegisterRequest;
import com.example.ragauthserver.mapper.UserMapper;
import com.example.ragauthserver.model.UserAccount;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthRegistrationController {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public AuthRegistrationController(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/register")
    @Transactional // User insert aur role insert dono saath commit honge ya dono rollback
    public ResponseEntity<Map<String, Object>> register(@Valid @RequestBody RegisterRequest req) {
        String normalizedEmail = req.email().trim().toLowerCase();

        if (userMapper.findByEmail(normalizedEmail) != null) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Email is already registered"));
        }

        UserAccount user = new UserAccount();
        user.setEmail(normalizedEmail);
        user.setFullName(req.fullName().trim());
        // BCrypt salt + hash: plain password kabhi DB mein nahi jaata
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setEnabled(true);

        userMapper.insertUser(user);
        userMapper.insertUserRole(user.getId(), "ROLE_USER");

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "userId", user.getId(),
                "email", user.getEmail(),
                "fullName", user.getFullName(),
                "role", "ROLE_USER"
        ));
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok", "service", "rag-auth-server");
    }
}
