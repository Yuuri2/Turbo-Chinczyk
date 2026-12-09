package com.turbochinczyk.backend.database;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public class StatsRepository {
    private final JdbcTemplate jdbcTemplate;

    public StatsRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** First user in the ranking gets a win, everyone else a loss. */
    @Transactional
    public void recordResult(List<Integer> rankingUserIds) {
        if (rankingUserIds.isEmpty()) {
            return;
        }
        jdbcTemplate.update(
                "UPDATE users SET wins = wins + 1 WHERE id = ?",
                rankingUserIds.getFirst());
        rankingUserIds.stream().skip(1).forEach(userId -> jdbcTemplate.update(
                "UPDATE users SET losses = losses + 1 WHERE id = ?",
                userId));
    }
}
