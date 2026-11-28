package com.scs.sms;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;

import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/** UT-SM: SMS gateways (Module 7), using a local fake SMS provider. */
class SmsGatewayTest {

    static HttpServer server;
    static final AtomicReference<String> lastBody = new AtomicReference<>();
    static final AtomicReference<String> lastAuth = new AtomicReference<>();
    static volatile int status = 200;

    @BeforeAll
    static void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/send", ex -> {
            lastBody.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            lastAuth.set(ex.getRequestHeaders().getFirst("Authorization"));
            byte[] r = (status == 200 ? "{\"status\":\"success\"}" : "{\"status\":\"error\"}").getBytes();
            ex.sendResponseHeaders(status, r.length);
            ex.getResponseBody().write(r);
            ex.close();
        });
        server.start();
    }

    @AfterAll
    static void stop() { server.stop(0); }

    /** Config pointing at the fake server (overrides read by SmsConfig.get). */
    static SmsConfig config() {
        String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/send";
        return new SmsConfig() {
            @Override public String get(String key, String def) {
                switch (key) {
                    case "sms.http.url": return url;
                    case "sms.http.method": return "POST";
                    case "sms.http.params": return "to={phone}&message={message}";
                    case "sms.http.auth.header": return "Authorization";
                    case "sms.http.auth.value": return "Bearer k1";
                    case "sms.http.success.contains": return "success";
                    default: return def;
                }
            }
        };
    }

    @Test @DisplayName("UT-SM-01 Simulated gateway always succeeds and is marked simulated")
    void simulated() {
        SmsGateway.SendResult r = new LogSmsGateway().send("+919100000010", "hi");
        assertTrue(r.success);
        assertTrue(r.simulated);
    }

    @Test @DisplayName("UT-SM-02 HTTP gateway sends number, URL-encoded text and API key")
    void httpSuccess() {
        status = 200;
        SmsGateway.SendResult r = new HttpSmsGateway(config()).send("+919100000010", "Dear Parent, 11/25 & more");
        assertTrue(r.success);
        assertFalse(r.simulated);
        assertEquals("Bearer k1", lastAuth.get());
        String body = URLDecoder.decode(lastBody.get(), StandardCharsets.UTF_8);
        assertEquals("to=+919100000010&message=Dear Parent, 11/25 & more", body);
    }

    @Test @DisplayName("UT-SM-03 HTTP error from provider reported as failure")
    void httpFailure() {
        status = 503;
        SmsGateway.SendResult r = new HttpSmsGateway(config()).send("+919100000010", "x");
        assertFalse(r.success);
        assertTrue(r.response.startsWith("HTTP 503"));
    }

    @Test @DisplayName("UT-SM-04 Missing gateway URL reported as failure, not a crash")
    void noUrl() {
        SmsConfig empty = new SmsConfig() { @Override public String get(String k, String d) { return k.equals("sms.http.url") ? "" : d; } };
        assertFalse(new HttpSmsGateway(empty).send("+919100000010", "x").success);
    }
}
