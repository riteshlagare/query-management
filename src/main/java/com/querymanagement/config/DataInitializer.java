package com.querymanagement.config;

import com.querymanagement.model.Role;
import com.querymanagement.model.User;
import com.querymanagement.repository.RoleRepository;
import com.querymanagement.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashSet;
import java.util.Set;

/** Runs once at startup: makes sure the two roles and a demo admin account exist. */
@Configuration
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    CommandLineRunner seedData(RoleRepository roleRepository,
                               UserRepository userRepository,
                               PasswordEncoder passwordEncoder,
                               @Value("${app.admin.email}") String adminEmail,
                               @Value("${app.admin.password}") String adminPassword) {
        return args -> {
            roleRepository.findByName("ROLE_USER")
                    .orElseGet(() -> roleRepository.save(new Role("ROLE_USER")));
            Role adminRole = roleRepository.findByName("ROLE_ADMIN")
                    .orElseGet(() -> roleRepository.save(new Role("ROLE_ADMIN")));

            String email = adminEmail.trim().toLowerCase();
            if (!userRepository.existsByEmail(email)) {
                Set<Role> roles = new HashSet<>();
                roles.add(adminRole);

                User admin = new User();
                admin.setFirstName("Admin");
                admin.setLastName("User");
                admin.setEmail(email);
                admin.setPassword(passwordEncoder.encode(adminPassword));
                admin.setEnabled(true);
                admin.setRoles(roles);
                userRepository.save(admin);

                log.warn("Created demo admin account '{}'. Set ADMIN_EMAIL and ADMIN_PASSWORD "
                        + "before running this anywhere public.", email);
            }
        };
    }
}
