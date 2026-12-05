package com.example.nuclearmod;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** Minimal client for OpenAI-compatible chat completion APIs. Runs off the server thread. */
public class AiClient {
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    public static CompletableFuture<String> complete(String endpoint, String key, String model, int maxTokens, boolean newParam, JsonArray messages) {
        try {
            JsonObject body = new JsonObject();
            body.addProperty("model", model);
            body.addProperty(newParam ? "max_completion_tokens" : "max_tokens", maxTokens);
            body.add("messages", messages);
            HttpRequest req = HttpRequest.newBuilder(URI.create(endpoint)).timeout(Duration.ofSeconds(150))
                    .header("Content-Type", "application/json").header("Authorization", "Bearer " + key)
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
            return HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString()).thenApply(r -> {
                if (r.statusCode() / 100 != 2) {
                    String b = r.body();
                    throw new CompletionException(new RuntimeException("HTTP " + r.statusCode() + ": " + (b.length() > 200 ? b.substring(0, 200) : b)));
                }
                JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
                return o.getAsJsonArray("choices").get(0).getAsJsonObject().getAsJsonObject("message").get("content").getAsString();
            });
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }
}
