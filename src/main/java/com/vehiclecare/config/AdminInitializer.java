package com.vehiclecare.config;

import com.vehiclecare.entity.Role;
import com.vehiclecare.entity.User;
import com.vehiclecare.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
public class AdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;
    private final String adminFullName;
    private final String adminPhone;

    public AdminInitializer(UserRepository userRepository,
                            PasswordEncoder passwordEncoder,
                            @Value("${app.admin.email:}") String adminEmail,
                            @Value("${app.admin.password:}") String adminPassword,
                            @Value("${app.admin.full-name:System Administrator}") String adminFullName,
                            @Value("${app.admin.phone:}") String adminPhone) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.adminFullName = adminFullName;
        this.adminPhone = adminPhone;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminEmail == null || adminEmail.isBlank()
                || adminPassword == null || adminPassword.isBlank()) {
            log.info("Initial administrator not configured. Set ADMIN_EMAIL and ADMIN_PASSWORD to create one.");
            return;
        }
        if (adminPassword.length() < 8) {
            log.warn("Initial administrator was not created because ADMIN_PASSWORD is shorter than 8 characters.");
            return;
        }
        if (userRepository.existsByEmailIgnoreCase(adminEmail.trim())) {
            log.info("An account already exists for {}. Initial administrator creation skipped.", adminEmail);
            return;
        }

        User admin = new User();
        admin.setFullName(adminFullName == null || adminFullName.isBlank()
                ? "System Administrator" : adminFullName.trim());
        admin.setEmail(adminEmail.trim().toLowerCase());
        admin.setPhone(adminPhone == null ? "" : adminPhone.trim());
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setRole(Role.ADMIN);
        admin.setCreatedAt(Instant.now());
        admin.setAddress("");
        admin.setAvatarColor("from-violet2-500 to-royal-500");

        userRepository.save(admin);
        log.info("Initial administrator account created for {}.", admin.getEmail());
    }
}
