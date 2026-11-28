package com.scs.sms;

/** A channel that delivers a text message to a phone number (Strategy pattern). */
public interface SmsGateway {

    /** Outcome of one send attempt. */
    final class SendResult {
        public final boolean success;
        public final boolean simulated;
        public final String response;
        public SendResult(boolean success, boolean simulated, String response) {
            this.success = success;
            this.simulated = simulated;
            this.response = response == null ? "" : (response.length() > 500 ? response.substring(0, 500) : response);
        }
    }

    /** @param phone E.164 number, e.g. +919876543210 */
    SendResult send(String phone, String message);

    /** Chooses the gateway from configuration. */
    static SmsGateway fromConfig(SmsConfig cfg) {
        return "http".equals(cfg.provider()) ? new HttpSmsGateway(cfg) : new LogSmsGateway();
    }
}
