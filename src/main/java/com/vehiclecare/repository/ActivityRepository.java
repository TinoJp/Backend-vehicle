package com.vehiclecare.repository;

import com.vehiclecare.entity.Activity;
import com.vehiclecare.entity.User;
import com.vehiclecare.service.D1DatabaseService;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public class ActivityRepository extends D1RepositorySupport {

    public ActivityRepository(D1DatabaseService database) {
        super(database);
    }

    public List<Activity> findByUserIdOrderByDateDesc(UUID userId) {
        return find("WHERE a.user_id = ? ORDER BY a.activity_date DESC", userId.toString());
    }

    public List<Activity> findAllByOrderByDateDesc() {
        return find("ORDER BY a.activity_date DESC");
    }

    public Activity save(Activity activity) {
        if (activity.getId() == null) activity.setId(UUID.randomUUID());
        if (activity.getDate() == null) activity.setDate(Instant.now());
        if (activity.getType() == null || activity.getType().isBlank()) activity.setType("info");
        Object[] values = {activity.getUser().getId().toString(), activity.getMessage(),
                activity.getDate().toString(), activity.getType()};
        if (existsById("activities", activity.getId())) {
            execute("UPDATE activities SET user_id = ?, message = ?, activity_date = ?, type = ? WHERE id = ?",
                    append(values, activity.getId().toString()));
        } else {
            execute("INSERT INTO activities (user_id, message, activity_date, type, id) VALUES (?, ?, ?, ?, ?)",
                    append(values, activity.getId().toString()));
        }
        return activity;
    }

    private List<Activity> find(String where, Object... params) {
        String sql = "SELECT " + D1EntityMapper.activityColumns("a", "a_") + ", "
                + D1EntityMapper.userColumns("u", "u_")
                + " FROM activities a JOIN users u ON u.id = a.user_id " + where;
        return rows(sql, params).stream().map(row -> {
            Activity activity = D1EntityMapper.activity(row, "a_");
            User user = D1EntityMapper.user(row, "u_");
            activity.setUser(user);
            return activity;
        }).toList();
    }

    private Object[] append(Object[] values, Object last) {
        Object[] result = java.util.Arrays.copyOf(values, values.length + 1);
        result[values.length] = last;
        return result;
    }
}
