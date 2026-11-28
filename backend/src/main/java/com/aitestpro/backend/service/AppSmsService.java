package com.aitestpro.backend.service;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.config.TwilioProperties;
import com.aitestpro.backend.domain.SmsOutboxMessage;
import com.aitestpro.backend.repository.SmsOutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sends real SMS to the user's phone via Twilio only (no local/demo SMS).
 */
@Service
public class AppSmsService {

    private static final Logger log = LoggerFactory.getLogger(AppSmsService.class);

    private final TwilioProperties twilioProperties;
    private final TwilioSmsService twilioSmsService;
    private final SmsOutboxRepository smsOutboxRepository;

    public AppSmsService(
            TwilioProperties twilioProperties,
            TwilioSmsService twilioSmsService,
            SmsOutboxRepository smsOutboxRepository
    ) {
        this.twilioProperties = twilioProperties;
        this.twilioSmsService = twilioSmsService;
        this.smsOutboxRepository = smsOutboxRepository;
    }

    /**
     * Sends OTP SMS. Returns the code the user actually receives
     * (Twilio trial {@code sms_2fa} may substitute the code).
     */
    @Transactional
    public String sendOtp(String toE164, String preferredCode, int ttlMinutes) {
        if (!twilioProperties.isConfigured()) {
            throw new BusinessException(
                    "Real SMS requires Twilio. Set TWILIO_ACCOUNT_SID, TWILIO_AUTH_TOKEN, and TWILIO_FROM_NUMBER, then restart the backend.");
        }
        String delivered = twilioSmsService.sendOtpSms(toE164, preferredCode, ttlMinutes);
        // Audit row without exposing OTP in application logs
        smsOutboxRepository.save(new SmsOutboxMessage(toE164, "[OTP message redacted]", "twilio"));
        log.info("OTP SMS dispatched via Twilio to {}", toE164);
        return delivered;
    }

    @Transactional
    public void send(String toE164, String body) {
        if (!twilioProperties.isConfigured()) {
            throw new BusinessException(
                    "Real SMS requires Twilio. Set TWILIO_ACCOUNT_SID, TWILIO_AUTH_TOKEN, and TWILIO_FROM_NUMBER, then restart the backend.");
        }
        twilioSmsService.sendSms(toE164, body);
        smsOutboxRepository.save(new SmsOutboxMessage(toE164, "[message redacted]", "twilio"));
        log.info("SMS dispatched via Twilio to {}", toE164);
    }
}
