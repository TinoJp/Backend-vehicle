package com.vehiclecare.repository;

import com.vehiclecare.entity.User;
import com.vehiclecare.entity.Role;
import com.vehiclecare.service.D1DatabaseService;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class UserRepository extends D1RepositorySupport {

    public UserRepository(D1DatabaseService database) {
        super(database);
    }

    public Optional<User> findById(UUID id) {
        return rows("SELECT " + D1EntityMapper.userColumns("u", "")
                + " FROM users u WHERE u.id = ?", id.toString()).stream()
                .findFirst().map(row -> D1EntityMapper.user(row, ""));
    }

    public Optional<User> findByEmailIgnoreCase(String email) {
        return rows("SELECT " + D1EntityMapper.userColumns("u", "")
                + " FROM users u WHERE LOWER(u.email) = LOWER(?)", email).stream()
                .findFirst().map(row -> D1EntityMapper.user(row, ""));
    }

    public boolean existsByEmailIgnoreCase(String email) {
        return !rows("SELECT id FROM users WHERE LOWER(email) = LOWER(?)", email).isEmpty();
    }

    public List<User> findAllByOrderByCreatedAtDesc() {
        return rows("SELECT " + D1EntityMapper.userColumns("u", "")
                + " FROM users u ORDER BY u.created_at DESC").stream()
                .map(row -> D1EntityMapper.user(row, "")).toList();
    }

    public User save(User user) {
        if (user.getId() == null) user.setId(UUID.randomUUID());
        if (user.getCreatedAt() == null) user.setCreatedAt(Instant.now());
        if (user.getRole() == null) user.setRole(Role.CUSTOMER);
        if (user.getPhone() == null) user.setPhone("");
        if (user.getAddress() == null) user.setAddress("");
        if (user.getAvatarColor() == null || user.getAvatarColor().isBlank()) {
            user.setAvatarColor("from-royal-500 to-electric-500");
        }

        if (existsById("users", user.getId())) {
            execute("UPDATE users SET full_name = ?, email = ?, phone = ?, password = ?, role = ?, "
                            + "created_at = ?, avatar_color = ?, address = ? WHERE id = ?",
                    user.getFullName(), user.getEmail(), user.getPhone(), user.getPassword(), user.getRole().name(),
                    user.getCreatedAt().toString(), user.getAvatarColor(), user.getAddress(), user.getId().toString());
        } else {
            execute("INSERT INTO users (id, full_name, email, phone, password, role, created_at, avatar_color, address) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    user.getId().toString(), user.getFullName(), user.getEmail(), user.getPhone(), user.getPassword(),
                    user.getRole().name(), user.getCreatedAt().toString(), user.getAvatarColor(), user.getAddress());
        }
        return user;
    }
}
