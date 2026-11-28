package com.scs.sms;

import java.util.logging.Logger;

/**
 * SIMULATED channel (sms.provider=log): writes the message to the server log instead of sending it.
 * Lets the project run and be demonstrated without a paid SMS account; messages are marked "simulated".
 */
public class LogSmsGateway implements SmsGateway {

    private static final Logger LOG = Logger.getLogger(LogSmsGateway.class.getName());

    @Override
    public SendResult send(String phone, String message) {
        LOG.info("[SIMULATED SMS] to " + phone + ": " + message);
        return new SendResult(true, true, "SIMULATED (sms.provider=log)");
    }
}
