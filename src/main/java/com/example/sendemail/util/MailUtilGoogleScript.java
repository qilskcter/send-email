package com.example.sendemail.util;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import jakarta.mail.MessagingException;

public class MailUtilGoogleScript {

    private static final HttpClient POST_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    private static final HttpClient GET_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public static void sendMail(String to, String from,
                                String subject, String body, boolean bodyIsHTML)
            throws MessagingException {

        String scriptUrl = System.getenv("GOOGLE_SCRIPT_URL");
        if (scriptUrl == null || scriptUrl.isBlank()) {
            throw new MessagingException("Missing GOOGLE_SCRIPT_URL environment variable.");
        }
        scriptUrl = scriptUrl.trim();

        if (scriptUrl.endsWith("/dev")) {
            throw new MessagingException(
                    "GOOGLE_SCRIPT_URL is using '/dev'. Please copy the Web App URL ending with '/exec'.");
        }

        String jsonPayload = "{"
                + "\"to\":\"" + escapeJson(to) + "\","
                + "\"subject\":\"" + escapeJson(subject) + "\","
                + "\"body\":\"" + escapeJson(body) + "\","
                + "\"isHtml\":" + bodyIsHTML + ","
                + "\"senderName\":\"Murach Email List\""
                + "}";

        HttpRequest postRequest = HttpRequest.newBuilder()
                .uri(URI.create(scriptUrl))
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(jsonPayload, StandardCharsets.UTF_8))
                .build();

        try {
            HttpResponse<String> response = POST_CLIENT.send(
                    postRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int status = response.statusCode();

            if (status == 301 || status == 302 || status == 303 || status == 307 || status == 308) {
                Optional<String> locationOpt = response.headers().firstValue("Location");
                if (locationOpt.isEmpty()) {
                    throw new MessagingException("Google Apps Script returned redirect without Location header.");
                }
                String location = locationOpt.get();
                if (location.contains("accounts.google.com")) {
                    throw new MessagingException(
                            "Google Apps Script blocked access. When deploying Web App, set 'Who has access' to 'Anyone'.");
                }
                HttpRequest getRequest = HttpRequest.newBuilder()
                        .uri(URI.create(location))
                        .timeout(Duration.ofSeconds(20))
                        .GET()
                        .build();
                response = GET_CLIENT.send(
                        getRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                status = response.statusCode();
            }

            String responseBody = (response.body() != null) ? response.body().trim() : "";
            if (status < 200 || status >= 300) {
                throw new MessagingException(
                        "Google Apps Script returned HTTP " + status + ": " + truncate(responseBody));
            }
            if (!"OK".equals(responseBody)) {
                throw new MessagingException(
                        "Google Apps Script did not return OK: " + truncate(responseBody));
            }
        } catch (IllegalArgumentException e) {
            throw new MessagingException("Invalid GOOGLE_SCRIPT_URL: " + e.getMessage(), e);
        } catch (IOException e) {
            throw new MessagingException("Network error calling Google Apps Script: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new MessagingException("Interrupted while calling Google Apps Script", e);
        }
    }

    private static String truncate(String text) {
        if (text == null) {
            return "";
        }
        return text.length() > 250 ? text.substring(0, 250) + "..." : text;
    }

    private static String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length() + 16);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                    break;
            }
        }
        return sb.toString();
    }
}
