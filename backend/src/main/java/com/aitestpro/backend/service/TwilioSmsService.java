package com.aitestpro.backend.service;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.config.TwilioProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sends SMS via Twilio REST API (international E.164). No Twilio SDK required.
 * <p>
 * Upgraded accounts: custom OTP body.<br>
 * Trial accounts: must use predefined template {@code sms_2fa}; Twilio fills the code —
 * we parse it from the API response so verify still works.
 */
@Service
public class TwilioSmsService {

    private static final Logger log = LoggerFactory.getLogger(TwilioSmsService.class);
    private static final Pattern CODE_IN_BODY = Pattern.compile("(?i)(?:code is|code:|is)\\s*(\\d{4,8})|\\b(\\d{6})\\b");
    private static final String TRIAL_2FA_TEMPLATE = "sms_2fa";

    private final TwilioProperties twilioProperties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    public TwilioSmsService(TwilioProperties twilioProperties, ObjectMapper objectMapper) {
        this.twilioProperties = twilioProperties;
        this.objectMapper = objectMapper;
    }

    /**
     * Sends an OTP SMS. Returns the code the user will actually receive
     * (may differ from {@code preferredCode} on Twilio trial template mode).
     */
    public String sendOtpSms(String toE164, String preferredCode, int ttlMinutes) {
        if (!twilioProperties.isConfigured()) {
            throw new BusinessException(
                    "SMS is not configured. Set TWILIO_ACCOUNT_SID, TWILIO_AUTH_TOKEN, and TWILIO_FROM_NUMBER.");
        }
        String customBody = "Your verification code is " + preferredCode
                + ". It expires in " + ttlMinutes + " minutes. Do not share it. — AI TestPro";
        MessageResult custom = createMessage(toE164, customBody);
        if (custom.ok()) {
            log.info("Twilio SMS accepted for {} (custom OTP body)", toE164);
            return preferredCode;
        }
        if (isTrialTemplateRequired(custom.status(), custom.body())) {
            log.info("Twilio trial requires sms_2fa template; retrying for {}", toE164);
            MessageResult trial = createMessage(toE164, TRIAL_2FA_TEMPLATE);
            if (!trial.ok()) {
                throw new BusinessException(friendlyTwilioError(trial.status(), trial.body(), toE164));
            }
            String delivered = parseCodeFromTwilioBody(trial.body());
            if (delivered == null) {
                throw new BusinessException(
                        "Twilio trial SMS was accepted but the OTP code could not be read from the response. "
                                + "Try again, or upgrade Twilio to send custom OTP messages.");
            }
            log.info("Twilio trial SMS (sms_2fa) accepted for {}", toE164);
            return delivered;
        }
        throw new BusinessException(friendlyTwilioError(custom.status(), custom.body(), toE164));
    }

    public void sendSms(String toE164, String body) {
        MessageResult result = createMessage(toE164, body);
        if (!result.ok()) {
            throw new BusinessException(friendlyTwilioError(result.status(), result.body(), toE164));
        }
        log.info("Twilio SMS accepted for {}", toE164);
    }

    private MessageResult createMessage(String toE164, String body) {
        String sid = twilioProperties.getAccountSid().trim();
        String token = twilioProperties.getAuthToken().trim();
        String from = twilioProperties.getFromNumber().trim();
        String url = "https://api.twilio.com/2010-04-01/Accounts/" + sid + "/Messages.json";
        String form = "To=" + enc(toE164) + "&From=" + enc(from) + "&Body=" + enc(body);
        String basic = Base64.getEncoder().encodeToString((sid + ":" + token).getBytes(StandardCharsets.UTF_8));

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(30))
                    .header("Authorization", "Basic " + basic)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("Twilio SMS failed status={} body={}", response.statusCode(), truncate(response.body()));
            }
            return new MessageResult(response.statusCode(), response.body());
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Twilio SMS error", ex);
            throw new BusinessException("Could not reach Twilio to send SMS. Check network and credentials.");
        }
    }

    private static boolean isTrialTemplateRequired(int status, String body) {
        String lower = body == null ? "" : body.toLowerCase();
        return status == 400 && (lower.contains("572006") || lower.contains("predefined sms templates")
                || lower.contains("invalid template name"));
    }

    private String parseCodeFromTwilioBody(String jsonOrText) {
        if (jsonOrText == null || jsonOrText.isBlank()) {
            return null;
        }
        String haystack = jsonOrText;
        try {
            JsonNode root = objectMapper.readTree(jsonOrText);
            if (root.hasNonNull("body")) {
                haystack = root.get("body").asText();
            }
        } catch (Exception ignored) {
            // plain text
        }
        Matcher m = CODE_IN_BODY.matcher(haystack);
        if (m.find()) {
            String g1 = m.group(1);
            String g2 = m.group(2);
            return g1 != null ? g1 : g2;
        }
        return null;
    }

    private static String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String truncate(String body) {
        if (body == null) {
            return "";
        }
        return body.length() > 300 ? body.substring(0, 300) + "…" : body;
    }

    private static String friendlyTwilioError(int httpStatus, String responseBody, String toE164) {
        String lower = responseBody == null ? "" : responseBody.toLowerCase();
        if (lower.contains("572006") || lower.contains("predefined sms templates")) {
            return "Twilio trial requires template sms_2fa. AI TestPro will use it automatically — if you still see this, restart the backend.";
        }
        if (lower.contains("572002") || lower.contains("verified recipient") || lower.contains("verified")) {
            return "Twilio trial can only SMS verified numbers. In Twilio Console → Verified Caller IDs, "
                    + "add and verify " + toE164 + " (+49 / +91 supported when verified), then try again.";
        }
        if (lower.contains("21608") || lower.contains("unverified")) {
            return "Destination " + toE164 + " is not verified on this Twilio trial. Verify it in Twilio Console first.";
        }
        if (lower.contains("21408") || lower.contains("permission") || lower.contains("geo")) {
            return "Twilio blocked SMS to this country. Enable SMS geo permissions for Germany (+49) / India (+91) "
                    + "in Twilio Console → Messaging → Settings → Geo Permissions.";
        }
        if (lower.contains("21211") || (lower.contains("invalid") && lower.contains("to"))) {
            return "Invalid mobile number " + toE164 + ". Use international format, e.g. +4917… or +9198….";
        }
        if (lower.contains("21606") || lower.contains("\"from\"")) {
            return "TWILIO_FROM_NUMBER is invalid or cannot send SMS. Use your Twilio sender (e.g. +4915888623971).";
        }
        if (httpStatus == 401 || lower.contains("authenticate")) {
            return "Twilio credentials rejected. Check TWILIO_ACCOUNT_SID and TWILIO_AUTH_TOKEN, then restart.";
        }
        return "Could not send SMS via Twilio (HTTP " + httpStatus
                + "). Check trial limits, verified numbers, and +49/+91 geo permissions.";
    }

    private record MessageResult(int status, String body) {
        boolean ok() {
            return status >= 200 && status < 300;
        }
    }
}
