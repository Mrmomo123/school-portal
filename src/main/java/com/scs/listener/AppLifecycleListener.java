package com.scs.listener;

import com.scs.sms.SmsDispatcher;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/** Starts / stops background services with the web application. */
@WebListener
public class AppLifecycleListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent e) {
        SmsDispatcher.start();
    }

    @Override
    public void contextDestroyed(ServletContextEvent e) {
        SmsDispatcher.stop();
    }
}
