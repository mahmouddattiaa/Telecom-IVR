package com.ist.telecom.ivr.repository;

import com.ist.telecom.ivr.model.RechargeRecord;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;

/** recharge_records table. Only SUCCESS rows are ever inserted. */
@Repository
public class RechargeRepository {

    private final JdbcTemplate jdbc;

    public RechargeRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<RechargeRecord> ROW_MAPPER = (rs, rowNum) -> new RechargeRecord(
            rs.getLong("id"),
            rs.getString("phone_number"),
            rs.getBigDecimal("amount"),
            rs.getString("card_last4"),
            rs.getString("status"),
            rs.getTimestamp("created_at").toInstant().atOffset(java.time.ZoneOffset.UTC)
    );

    public long save(String phoneNumber, BigDecimal amount, String cardLast4) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(conn -> {
            PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO recharge_records (phone_number, amount, card_last4, status) VALUES (?, ?, ?, 'SUCCESS')",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, phoneNumber);
            ps.setBigDecimal(2, amount);
            ps.setString(3, cardLast4);
            return ps;
        }, keys);
        Number id = keys.getKey();
        if (id == null) {
            throw new IllegalStateException("INSERT did not return a generated key");
        }
        return id.longValue();
    }

    public List<RechargeRecord> findByCaller(String phoneNumber) {
        return jdbc.query(
                "SELECT id, phone_number, amount, card_last4, status, created_at FROM recharge_records " +
                        "WHERE phone_number = ? ORDER BY id DESC",
                ROW_MAPPER, phoneNumber);
    }
}
