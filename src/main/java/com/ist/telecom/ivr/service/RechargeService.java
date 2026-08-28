package com.ist.telecom.ivr.service;

import com.ist.telecom.ivr.dto.RechargeRequest;
import com.ist.telecom.ivr.dto.RechargeResponse;
import com.ist.telecom.ivr.exception.SubscriberNotFoundException;
import com.ist.telecom.ivr.repository.RechargeRepository;
import com.ist.telecom.ivr.repository.SubscriberRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Recharge is a fictional, lab-only operation. Card number and CVV are accepted on the wire
 * for realism but never stored or logged — only cardLast4 survives into the DB.
 *
 * Flow (single @Transactional):
 *   1. Normalize the phone, look up the subscriber (404 if missing).
 *   2. SELECT ... FOR UPDATE on the subscriber row (lock; safety net, not a correctness gate).
 *   3. UPDATE balance += amount.
 *   4. INSERT recharge_records (cardLast4 only).
 *   5. Return the new balance + the generated transaction id.
 *
 * If anything throws, the transaction rolls back and no row is left behind.
 */
@Service
public class RechargeService {

    private static final Logger log = LoggerFactory.getLogger(RechargeService.class);

    private final SubscriberRepository subscribers;
    private final RechargeRepository recharges;
    private final PhoneNumberNormalizer normalizer;

    public RechargeService(SubscriberRepository subscribers,
                           RechargeRepository recharges,
                           PhoneNumberNormalizer normalizer) {
        this.subscribers = subscribers;
        this.recharges = recharges;
        this.normalizer = normalizer;
    }

    @Transactional
    public RechargeResponse recharge(RechargeRequest request) {
        String phone = normalizer.normalize(request.phoneNumber());
        BigDecimal amount = request.amount();

        // Lock the row; 404 if the subscriber is unknown.
        if (!subscribers.existsForUpdate(phone)) {
            throw new SubscriberNotFoundException(phone);
        }

        // Money in: always positive. The CHECK constraint enforces it at the DB level too.
        BigDecimal newBalance = subscribers.incrementBalance(phone, amount);

        // Persist cardLast4 only. Full card number and CVV are dropped here.
        String cardLast4 = extractLast4(request.cardNumber());
        long transactionId = recharges.save(phone, amount, cardLast4);

        log.info("Recharge ok: phone={}, amount={}, transactionId={}", phone, amount, transactionId);
        return new RechargeResponse(transactionId, phone, amount, newBalance, "SUCCESS");
    }

    private static String extractLast4(String cardNumber) {
        return cardNumber.substring(cardNumber.length() - 4);
    }
}
