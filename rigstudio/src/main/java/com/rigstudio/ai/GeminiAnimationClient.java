package com.rigstudio.ai;

import com.rigstudio.data.AnimationClip;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collection;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous client-side HTTP caller to Google's Gemini Developer API using Java 17 HttpClient.
 * Sends the player's pasted API key only in the x-goog-api-key header (never in URLs or logs).
 */
public final class GeminiAnimationClient {
    private static final String BASE_URL = "https://generativelanguage.googleapis.com/v1beta";
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    private GeminiAnimationClient() {
    }

    public static CompletableFuture<AnimationClip> generateOrRefine(
            String apiKey,
            String modelName,
            String prompt,
            String entityLabel,
            Collection<String> availableBones,
            int preferredDurationTicks,
            boolean preferredLoop,
            AnimationClip existingClipToRefine
    ) {
        if (apiKey == null || apiKey.isBlank()) {
            return CompletableFuture.failedFuture(new IllegalStateException("Paste and save a Gemini API key first."));
        }
        if (prompt == null || prompt.isBlank()) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Enter an animation prompt first."));
        }
        String model = GeminiConfig.sanitizeModel(modelName);
        if (model.isEmpty()) {
            model = GeminiConfig.DEFAULT_MODEL;
        }
        String body = GeminiResponseParser.buildGenerateRequestBody(
                prompt, entityLabel, availableBones, preferredDurationTicks, preferredLoop, existingClipToRefine
        );
        URI uri = URI.create(BASE_URL + "/models/" + model + ":generateContent");
        HttpRequest req = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(45))
                .header("Content-Type", "application/json; charset=utf-8")
                .header("x-goog-api-key", apiKey.trim())
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        return HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .thenApply(resp -> {
                    int code = resp.statusCode();
                    if (code < 200 || code >= 300) {
                        throw new RuntimeException(GeminiResponseParser.formatHttpError(code, resp.body()));
                    }
                    return GeminiResponseParser.parseClipFromResponse(resp.body(), availableBones);
                });
    }

    public static CompletableFuture<String> testApiKey(String apiKey, String modelName) {
        if (apiKey == null || apiKey.isBlank()) {
            return CompletableFuture.failedFuture(new IllegalStateException("No API key entered."));
        }
        String model = GeminiConfig.sanitizeModel(modelName);
        if (model.isEmpty()) {
            model = GeminiConfig.DEFAULT_MODEL;
        }
        URI uri = URI.create(BASE_URL + "/models/" + model);
        HttpRequest req = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(15))
                .header("x-goog-api-key", apiKey.trim())
                .GET()
                .build();
        final String resolvedModel = model;
        return HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .thenApply(resp -> {
                    int code = resp.statusCode();
                    if (code >= 200 && code < 300) {
                        return "Connected (" + resolvedModel + ")";
                    }
                    throw new RuntimeException(GeminiResponseParser.formatHttpError(code, resp.body()));
                });
    }
}
