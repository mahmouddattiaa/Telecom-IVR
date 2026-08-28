package com.ist.telecom.ivr.service;

import com.ist.telecom.ivr.dto.SmsRequestPayload;
import com.ist.telecom.ivr.dto.SmsRequestResponse;
import com.ist.telecom.ivr.exception.SubscriberNotFoundException;
import com.ist.telecom.ivr.repository.SmsRequestRepository;
import com.ist.telecom.ivr.repository.SubscriberRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records a simulated SMS request for the other-services branches.
 * We only persist that the request was accepted; no real SMS provider is contacted.
 */
@Service
public class SmsRequestService {

    private static final Logger log = LoggerFactory.getLogger(SmsRequestService.class);

    private final SubscriberRepository subscribers;
    private final SmsRequestRepository smsRequests;
    private final PhoneNumberNormalizer normalizer;

    public SmsRequestService(SubscriberRepository subscribers,
                             SmsRequestRepository smsRequests,
                             PhoneNumberNormalizer normalizer) {
        this.subscribers = subscribers;
        this.smsRequests = smsRequests;
        this.normalizer = normalizer;
    }

    @Transactional
    public SmsRequestResponse request(SmsRequestPayload payload) {
        String phone = normalizer.normalize(payload.phoneNumber());
        if (!subscribers.exists(phone)) {
            throw new SubscriberNotFoundException(phone);
        }
        long id = smsRequests.save(phone, payload.topic());
        log.info("SMS request accepted: phone={}, topic={}, id={}", phone, payload.topic(), id);
        return new SmsRequestResponse(id, phone, payload.topic(), "ACCEPTED");
    }
}
