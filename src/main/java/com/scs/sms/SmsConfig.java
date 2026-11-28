package com.scs.sms;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** Reads sms.properties; environment variables (SMS_PROVIDER, SMS_HTTP_URL, ...) override it. */
public class SmsConfig {

    private final Properties p = new Properties();

    public SmsConfig() {
        try (InputStream in = SmsConfig.class.getClassLoader().getResourceAsStream("sms.properties")) {
            if (in != null) p.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read sms.properties", e);
        }
    }

    /** Property value; env var name is the key upper-cased with dots replaced by underscores. */
    public String get(String key, String def) {
        String env = System.getenv(key.toUpperCase().replace('.', '_'));
        if (env != null && !env.isBlank()) return env.trim();
        String v = p.getProperty(key);
        return v == null || v.isBlank() ? def : v.trim();
    }

    public String provider() { return get("sms.provider", "log").toLowerCase(); }
    public String schoolName() { return get("school.name", "School Portal"); }
}
