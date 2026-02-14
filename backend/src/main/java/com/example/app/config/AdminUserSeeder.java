package com.example.app.config;

import com.example.app.entity.Role;
import com.example.app.entity.User;
import com.example.app.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Ensures demo user "admin" exists with password "password" and role OWNER.
 */
@Component
public class AdminUserSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminUserSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        userRepository.findByUsername("admin").ifPresent(user -> {
            boolean changed = false;
            if (!passwordEncoder.matches("password", user.getPassword())) {
                user.setPassword(passwordEncoder.encode("password"));
                changed = true;
            }
            if (user.getRole() != Role.OWNER) {
                user.setRole(Role.OWNER);
                changed = true;
            }
            if (changed) userRepository.save(user);
        });
    }
}
