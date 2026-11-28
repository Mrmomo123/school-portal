package com.scs.sms;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Generic HTTP SMS gateway (sms.provider=http). Works with most Indian / international SMS APIs
 * that accept the number and text as query or form parameters plus an API-key header.
 */
public class HttpSmsGateway implements SmsGateway {

    private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private final String url, method, params, authHeader, authValue, successContains;

    public HttpSmsGateway(SmsConfig c) {
        url = c.get("sms.http.url", "");
        method = c.get("sms.http.method", "POST").toUpperCase();
        params = c.get("sms.http.params", "to={phone}&message={message}");
        authHeader = c.get("sms.http.auth.header", "");
        authValue = c.get("sms.http.auth.value", "");
        successContains = c.get("sms.http.success.contains", "");
    }

    @Override
    public SendResult send(String phone, String message) {
        if (url.isBlank()) return new SendResult(false, false, "sms.http.url is not configured");
        String phone10 = phone.length() > 10 ? phone.substring(phone.length() - 10) : phone;
        String query = params.replace("{phone}", enc(phone)).replace("{phone10}", enc(phone10)).replace("{message}", enc(message));
        try {
            HttpRequest.Builder b;
            if ("GET".equals(method)) {
                b = HttpRequest.newBuilder(URI.create(url + (url.contains("?") ? "&" : "?") + query)).GET();
            } else {
                b = HttpRequest.newBuilder(URI.create(url))
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(query));
            }
            b.timeout(Duration.ofSeconds(15));
            if (!authHeader.isBlank() && !authValue.isBlank()) b.header(authHeader, authValue);
            HttpResponse<String> r = CLIENT.send(b.build(), HttpResponse.BodyHandlers.ofString());
            boolean ok = r.statusCode() / 100 == 2 && (successContains.isBlank() || r.body().contains(successContains));
            return new SendResult(ok, false, "HTTP " + r.statusCode() + ": " + r.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new SendResult(false, false, "Interrupted");
        } catch (Exception e) {
            return new SendResult(false, false, e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }
}
