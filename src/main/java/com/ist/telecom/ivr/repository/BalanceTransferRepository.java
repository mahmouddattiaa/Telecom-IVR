package com.ist.telecom.ivr.repository;

import com.ist.telecom.ivr.model.BalanceTransfer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;

/** balance_transfers table. Only SUCCESS rows are ever inserted. */
@Repository
public class BalanceTransferRepository {

    private final JdbcTemplate jdbc;

    public BalanceTransferRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<BalanceTransfer> ROW_MAPPER = (rs, rowNum) -> new BalanceTransfer(
            rs.getLong("id"),
            rs.getString("from_phone"),
            rs.getString("to_phone"),
            rs.getBigDecimal("amount"),
            rs.getString("status"),
            rs.getTimestamp("created_at").toInstant().atOffset(java.time.ZoneOffset.UTC)
    );

    public long save(String fromPhone, String toPhone, BigDecimal amount) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(conn -> {
            PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO balance_transfers (from_phone, to_phone, amount, status) VALUES (?, ?, ?, 'SUCCESS')",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, fromPhone);
            ps.setString(2, toPhone);
            ps.setBigDecimal(3, amount);
            return ps;
        }, keys);
        Number id = keys.getKey();
        if (id == null) {
            throw new IllegalStateException("INSERT did not return a generated key");
        }
        return id.longValue();
    }

    public List<BalanceTransfer> findByFromPhone(String fromPhone) {
        return jdbc.query(
                "SELECT id, from_phone, to_phone, amount, status, created_at FROM balance_transfers " +
                        "WHERE from_phone = ? ORDER BY id DESC",
                ROW_MAPPER, fromPhone);
    }
}
