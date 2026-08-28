package com.ist.telecom.ivr.service;

import com.ist.telecom.ivr.dto.BalanceTransferRequest;
import com.ist.telecom.ivr.dto.BalanceTransferResponse;
import com.ist.telecom.ivr.exception.InsufficientBalanceException;
import com.ist.telecom.ivr.exception.SameNumberTransferException;
import com.ist.telecom.ivr.exception.SubscriberNotFoundException;
import com.ist.telecom.ivr.repository.BalanceTransferRepository;
import com.ist.telecom.ivr.repository.SubscriberRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class BalanceTransferService {

    private static final Logger log = LoggerFactory.getLogger(BalanceTransferService.class);

    private final SubscriberRepository subscribers;
    private final BalanceTransferRepository transfers;
    private final PhoneNumberNormalizer normalizer;

    public BalanceTransferService(SubscriberRepository subscribers,
                                  BalanceTransferRepository transfers,
                                  PhoneNumberNormalizer normalizer) {
        this.subscribers = subscribers;
        this.transfers = transfers;
        this.normalizer = normalizer;
    }

    @Transactional
    public BalanceTransferResponse transfer(BalanceTransferRequest request) {
        String fromPhone = normalizer.normalize(request.fromPhoneNumber());
        String toPhone = normalizer.normalize(request.toPhoneNumber());
        BigDecimal amount = request.amount();

        if (fromPhone.equals(toPhone)) {
            throw new SameNumberTransferException();
        }

        // Lock both rows in deterministic order to prevent deadlocks.
        String first = fromPhone.compareTo(toPhone) < 0 ? fromPhone : toPhone;
        String second = fromPhone.compareTo(toPhone) < 0 ? toPhone : fromPhone;
        if (!subscribers.existsForUpdate(first)) {
            throw new SubscriberNotFoundException(first);
        }
        if (!subscribers.existsForUpdate(second)) {
            throw new SubscriberNotFoundException(second);
        }

        BigDecimal sourceBalance = subscribers.balanceForUpdate(fromPhone);
        if (sourceBalance.compareTo(amount) < 0) {
            throw new InsufficientBalanceException(fromPhone);
        }

        BigDecimal newSourceBalance = subscribers.incrementBalance(fromPhone, amount.negate());
        subscribers.incrementBalance(toPhone, amount);
        long transactionId = transfers.save(fromPhone, toPhone, amount);

        log.info("Transfer ok: from={}, to={}, amount={}, transactionId={}", fromPhone, toPhone, amount, transactionId);
        return new BalanceTransferResponse(transactionId, fromPhone, toPhone, amount, newSourceBalance, "SUCCESS");
    }
}
