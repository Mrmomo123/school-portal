package com.scs.sms;

import com.scs.dao.ParentNotificationDAO;
import com.scs.model.ParentNotification;

import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Background sender for the parent-notification outbox.
 * Runs every 30 seconds and immediately after a remark is saved, on a single worker thread,
 * so web requests never wait for the SMS provider.
 */
public final class SmsDispatcher {

    private static final Logger LOG = Logger.getLogger(SmsDispatcher.class.getName());
    private static final ParentNotificationDAO DAO = new ParentNotificationDAO();

    private static ScheduledExecutorService executor;
    private static SmsGateway gateway;

    private SmsDispatcher() { }

    public static synchronized void start() {
        if (executor != null) return;
        SmsConfig cfg = new SmsConfig();
        gateway = SmsGateway.fromConfig(cfg);
        LOG.info("SMS dispatcher started, provider = " + cfg.provider()
                + ("log".equals(cfg.provider()) ? " (SIMULATED - no real SMS is sent)" : ""));
        executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "sms-dispatcher");
            t.setDaemon(true);
            return t;
        });
        try { DAO.resetStuck(); } catch (SQLException e) { LOG.log(Level.WARNING, "Could not reset stuck messages", e); }
        executor.scheduleWithFixedDelay(SmsDispatcher::processDue, 5, 30, TimeUnit.SECONDS);
    }

    public static synchronized void stop() {
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    /** Ask the worker to send due messages now (e.g. right after a remark is saved). */
    public static synchronized void triggerNow() {
        if (executor != null) executor.execute(SmsDispatcher::processDue);
    }

    /** Sends all messages that are due. Runs only on the dispatcher thread. */
    static void processDue() {
        try {
            List<ParentNotification> batch;
            while (!(batch = DAO.claimDue(20)).isEmpty()) {
                for (ParentNotification n : batch) {
                    SmsGateway.SendResult r = gateway.send(n.getPhone(), n.getMessage());
                    if (r.success) DAO.markSent(n.getNotificationId(), r.simulated, r.response);
                    else {
                        LOG.warning("SMS " + n.getNotificationId() + " failed (attempt " + n.getAttempts() + "): " + r.response);
                        DAO.markFailedAttempt(n.getNotificationId(), n.getAttempts(), r.response);
                    }
                }
            }
        } catch (Exception e) {      // never let the scheduler die
            LOG.log(Level.WARNING, "SMS dispatch error", e);
        }
    }
}
