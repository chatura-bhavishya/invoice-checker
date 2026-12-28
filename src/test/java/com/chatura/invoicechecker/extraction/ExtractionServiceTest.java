package com.chatura.invoicechecker.extraction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

/** Uses a small fake Gemini server, so the tests need no key and no internet. */
class ExtractionServiceTest {

    private String received;
    private int calls;

    private String callFakeGemini(int firstStatus, int laterStatus, String body) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            received = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] reply = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(++calls == 1 ? firstStatus : laterStatus, reply.length);
            exchange.getResponseBody().write(reply);
            exchange.close();
        });
        server.start();
        try {
            String url = "http://localhost:" + server.getAddress().getPort();
            return new ExtractionService("key", "test-model", url).read(new byte[] {1, 2, 3}, "image/png");
        } finally {
            server.stop(0);
        }
    }

    private static final String GOOD = """
            {"candidates":[{"content":{"parts":[{"text":"{\\"vendorName\\":\\"Deccan\\",\\"total\\":\\"1,200.00\\"}"}]}}]}
            """;

    @Test
    void sendsTheFileAndReadsTheAnswer() throws IOException {
        String answer = callFakeGemini(200, 200, GOOD);
        assertTrue(received.contains("\"data\":\"AQID\""));
        assertTrue(received.contains("\"mime_type\":\"image/png\""));
        assertTrue(received.contains("\"documentCount\""));
        ExtractedInvoice invoice = new ExtractionService("", "m", "u").parse(answer);
        assertEquals("Deccan", invoice.vendorName());
        assertEquals("1,200.00", invoice.total());
    }

    @Test
    void triesOnceMoreAfterAServerError() throws IOException {
        callFakeGemini(503, 200, GOOD);
        assertEquals(2, calls);
    }

    @Test
    void problemsBecomeClearMessages() {
        assertTrue(assertThrows(ExtractionException.class, () -> callFakeGemini(429, 429, "{}")).getMessage().contains("free limit"));
        assertThrows(ExtractionException.class, () -> callFakeGemini(200, 200, "{}"));
        ExtractionService noKey = new ExtractionService("", "m", "http://localhost");
        assertThrows(ExtractionException.class, () -> noKey.read(new byte[0], "image/png"));
        assertThrows(ExtractionException.class, () -> noKey.parse("not json"));
    }
}
