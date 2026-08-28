package com.ist.telecom.ivr.repository;

import com.ist.telecom.ivr.model.Subscriber;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Subscribers table. SQLite has no FOR UPDATE — write serialization is
 * guaranteed by SQLite's single-writer model, so the @Transactional boundary
 * on the calling service is enough to keep balance checks + updates atomic.
 */
@Repository
public class SubscriberRepository {

    private final JdbcTemplate jdbc;

    public SubscriberRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<Subscriber> ROW_MAPPER = (rs, rowNum) -> new Subscriber(
            rs.getString("phone_number"),
            rs.getBigDecimal("balance"),
            rs.getTimestamp("created_at").toInstant().atOffset(java.time.ZoneOffset.UTC)
    );

    public boolean exists(String phoneNumber) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM subscribers WHERE phone_number = ?",
                Integer.class, phoneNumber);
        return count != null && count > 0;
    }

    public Optional<Subscriber> findByPhone(String phoneNumber) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    "SELECT phone_number, balance, created_at FROM subscribers WHERE phone_number = ?",
                    ROW_MAPPER, phoneNumber));
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public List<Subscriber> findAll() {
        return jdbc.query(
                "SELECT phone_number, balance, created_at FROM subscribers ORDER BY phone_number",
                ROW_MAPPER);
    }

    /**
     * Verify the row exists inside a transaction. Equivalent to MySQL's
     * SELECT ... FOR UPDATE — SQLite serializes writes anyway, so no lock
     * is needed; the call is just an existence check.
     */
    public boolean existsForUpdate(String phoneNumber) {
        return exists(phoneNumber);
    }

    /** Read the balance inside a transaction. */
    public BigDecimal balanceForUpdate(String phoneNumber) {
        return jdbc.queryForObject(
                "SELECT balance FROM subscribers WHERE phone_number = ?",
                BigDecimal.class, phoneNumber);
    }

    /**
     * Apply a delta to the balance. Positive for credit, negative for debit.
     * Returns the new balance. Caller must be inside a @Transactional method
     * so SQLite's write lock keeps the read-then-update atomic.
     */
    public BigDecimal incrementBalance(String phoneNumber, BigDecimal delta) {
        jdbc.update(
                "UPDATE subscribers SET balance = balance + ? WHERE phone_number = ?",
                delta, phoneNumber);
        return balanceForUpdate(phoneNumber);
    }
}
