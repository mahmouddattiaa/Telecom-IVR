package com.ist.telecom.ivr.repository;

import com.ist.telecom.ivr.model.SmsRequest;
import com.ist.telecom.ivr.model.SmsTopic;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;

/** sms_requests table. Only ACCEPTED rows are ever inserted. */
@Repository
public class SmsRequestRepository {

    private final JdbcTemplate jdbc;

    public SmsRequestRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<SmsRequest> ROW_MAPPER = (rs, rowNum) -> new SmsRequest(
            rs.getLong("id"),
            rs.getString("phone_number"),
            SmsTopic.valueOf(rs.getString("topic")),
            rs.getString("status"),
            rs.getTimestamp("created_at").toInstant().atOffset(java.time.ZoneOffset.UTC)
    );

    public long save(String phoneNumber, SmsTopic topic) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(conn -> {
            PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO sms_requests (phone_number, topic, status) VALUES (?, ?, 'ACCEPTED')",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, phoneNumber);
            ps.setString(2, topic.name());
            return ps;
        }, keys);
        Number id = keys.getKey();
        if (id == null) {
            throw new IllegalStateException("INSERT did not return a generated key");
        }
        return id.longValue();
    }
}
