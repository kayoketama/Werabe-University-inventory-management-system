package com.werabe.inventory.desktop.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.werabe.inventory.desktop.auth.SessionContext;
import com.werabe.inventory.desktop.config.AppConfig;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reusable HTTP/REST client communicating with the existing Spring Boot REST API.
 * Automatically injects Bearer JWT headers, caches read GETs briefly for snappy local navigation,
 * invalidates caches on writes, unwraps JSON/Page responses, and maps errors cleanly.
 */
public class ApiClient {

    private static final long GET_CACHE_TTL_MILLIS = 15_000L;

    public record HealthStatus(boolean apiUp, boolean dbUp, long latencyMs, String summary) {}

    private record CacheEntry(String body, long expiresAtMillis) {
        boolean isValid() {
            return System.currentTimeMillis() < expiresAtMillis;
        }
    }

    private final AppConfig config;
    private final SessionContext sessionContext;
    private final HttpClient httpClient;
    private final ObjectMapper mapper;
    private final ConcurrentHashMap<String, CacheEntry> getCache = new ConcurrentHashMap<>();
    private volatile String baseUrl;
    private volatile Runnable unauthorizedHandler;

    public ApiClient(AppConfig config, SessionContext sessionContext) {
        this.config = config;
        this.baseUrl = config.getApiBaseUrl();
        this.sessionContext = sessionContext;
        this.mapper = JsonMapper.get();
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(Math.min(5, config.getTimeoutSeconds())))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public void setUnauthorizedHandler(Runnable unauthorizedHandler) {
        this.unauthorizedHandler = unauthorizedHandler;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String newBaseUrl) {
        this.baseUrl = AppConfig.normalizeBaseUrl(newBaseUrl);
        invalidateCache();
    }

    public void invalidateCache() {
        getCache.clear();
    }

    public HealthStatus checkServerHealth() {
        long start = System.nanoTime();
        try {
            HttpRequest healthReq = HttpRequest.newBuilder()
                    .uri(URI.create(buildUrl("/api/health")))
                    .timeout(Duration.ofSeconds(4))
                    .header("Accept", "application/json")
                    .GET()
                    .build();
            HttpResponse<String> healthResp = httpClient.send(healthReq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            long latencyMs = Math.max(1L, (System.nanoTime() - start) / 1_000_000L);
            if (healthResp.statusCode() < 200 || healthResp.statusCode() >= 300) {
                return new HealthStatus(false, false, latencyMs,
                        "Server responded with HTTP " + healthResp.statusCode() + " (" + latencyMs + " ms)");
            }

            boolean dbUp = false;
            try {
                HttpRequest dbReq = HttpRequest.newBuilder()
                        .uri(URI.create(buildUrl("/api/health/db")))
                        .timeout(Duration.ofSeconds(4))
                        .header("Accept", "application/json")
                        .GET()
                        .build();
                HttpResponse<String> dbResp = httpClient.send(dbReq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                dbUp = dbResp.statusCode() >= 200 && dbResp.statusCode() < 300;
            } catch (Exception ignored) {
                dbUp = false;
            }

            if (dbUp) {
                return new HealthStatus(true, true, latencyMs,
                        "Online • API & MySQL ready (" + latencyMs + " ms)");
            }
            return new HealthStatus(true, false, latencyMs,
                    "API reachable, MySQL health offline (" + latencyMs + " ms)");
        } catch (HttpTimeoutException e) {
            return new HealthStatus(false, false, 4000, "Connection timed out after 4s");
        } catch (ConnectException | UnknownHostException e) {
            return new HealthStatus(false, false, 0, "Server unreachable at " + baseUrl);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new HealthStatus(false, false, 0, "Connection check interrupted");
        } catch (IOException e) {
            return new HealthStatus(false, false, 0, "Unable to reach server: " + baseUrl);
        }
    }

    public <T> T get(String path, Class<T> responseType) throws ApiException {
        String body = execute("GET", path, null, true);
        return parseObject(body, responseType);
    }

    public <T> T get(String path, TypeReference<T> typeReference) throws ApiException {
        String body = execute("GET", path, null, true);
        return parseType(body, typeReference);
    }

    public <T> List<T> getList(String path, Class<T> elementType) throws ApiException {
        String body = execute("GET", path, null, true);
        return parseList(body, elementType);
    }

    public JsonNode getJson(String path) throws ApiException {
        String body = execute("GET", path, null, true);
        return parseJsonNode(body);
    }

    public <T> T post(String path, Object payload, Class<T> responseType) throws ApiException {
        return post(path, payload, responseType, true);
    }

    public <T> T post(String path, Object payload, Class<T> responseType, boolean includeAuth) throws ApiException {
        String body = execute("POST", path, payload, includeAuth);
        if (responseType == Void.class || responseType == void.class) {
            return null;
        }
        return parseObject(body, responseType);
    }

    public void postVoid(String path, Object payload) throws ApiException {
        execute("POST", path, payload, true);
    }

    public <T> T put(String path, Object payload, Class<T> responseType) throws ApiException {
        String body = execute("PUT", path, payload, true);
        if (responseType == Void.class || responseType == void.class) {
            return null;
        }
        return parseObject(body, responseType);
    }

    public void putVoid(String path, Object payload) throws ApiException {
        execute("PUT", path, payload, true);
    }

    public <T> T patch(String path, Object payload, Class<T> responseType) throws ApiException {
        String body = execute("PATCH", path, payload, true);
        if (responseType == Void.class || responseType == void.class) {
            return null;
        }
        return parseObject(body, responseType);
    }

    public void delete(String path) throws ApiException {
        execute("DELETE", path, null, true);
    }

    public static String encodeQueryParam(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private String execute(String method, String path, Object payload, boolean includeAuth) throws ApiException {
        String fullUrl = buildUrl(path);
        String cacheKey = null;
        if ("GET".equals(method)) {
            cacheKey = buildCacheKey(fullUrl, includeAuth);
            CacheEntry cached = getCache.get(cacheKey);
            if (cached != null) {
                if (cached.isValid()) {
                    return cached.body();
                }
                getCache.remove(cacheKey, cached);
            }
        } else {
            invalidateCache();
        }

        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(fullUrl))
                .timeout(Duration.ofSeconds(config.getTimeoutSeconds()))
                .header("Accept", "application/json")
                .header("X-Client-App", "werabe-desktop-swing");

        if (includeAuth && sessionContext.isAuthenticated()) {
            builder.header("Authorization", "Bearer " + sessionContext.getJwtToken());
        }

        HttpRequest.BodyPublisher bodyPublisher;
        if (payload != null) {
            try {
                String json = mapper.writeValueAsString(payload);
                builder.header("Content-Type", "application/json");
                bodyPublisher = HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new ApiException("Unable to serialize request data.", 0, false, e);
            }
        } else if ("POST".equals(method) || "PUT".equals(method) || "PATCH".equals(method)) {
            builder.header("Content-Type", "application/json");
            bodyPublisher = HttpRequest.BodyPublishers.noBody();
        } else {
            bodyPublisher = HttpRequest.BodyPublishers.noBody();
        }

        builder.method(method, bodyPublisher);

        HttpResponse<String> response;
        try {
            response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (HttpTimeoutException e) {
            throw new ApiException("Request timed out while contacting " + baseUrl + ".", 0, true, e);
        } catch (ConnectException | UnknownHostException e) {
            throw new ApiException("Unable to connect to " + baseUrl + ". Verify the API server is running.", 0, true, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException("Request was interrupted.", 0, true, e);
        } catch (IOException e) {
            throw new ApiException("Unable to connect to " + baseUrl + ".", 0, true, e);
        }

        int status = response.statusCode();
        String responseBody = response.body() == null ? "" : response.body().trim();

        if (status >= 200 && status < 300) {
            if ("GET".equals(method) && cacheKey != null) {
                getCache.put(cacheKey, new CacheEntry(responseBody, System.currentTimeMillis() + GET_CACHE_TTL_MILLIS));
            }
            return responseBody;
        }

        String serverMessage = extractErrorMessage(responseBody);

        if (status == 401) {
            invalidateCache();
            if (includeAuth && unauthorizedHandler != null && sessionContext.isAuthenticated()) {
                unauthorizedHandler.run();
            }
            String msg = serverMessage != null ? serverMessage : "Invalid credentials or expired session. Please sign in again.";
            throw new ApiException(msg, 401);
        }
        if (status == 403) {
            String msg = serverMessage != null ? serverMessage : "Access denied: your role does not have permission for this action.";
            throw new ApiException(msg, 403);
        }
        if (status == 404) {
            String msg = serverMessage != null ? serverMessage : "Requested record or endpoint was not found on the server.";
            throw new ApiException(msg, 404);
        }
        if (status == 405) {
            String msg = serverMessage != null ? serverMessage : "This operation is not supported by the current server endpoint (HTTP 405).";
            throw new ApiException(msg, 405);
        }
        if (status == 400 || status == 409 || status == 422) {
            String msg = serverMessage != null ? serverMessage : "Validation failed. Please review your input.";
            throw new ApiException(msg, status);
        }
        if (status >= 500) {
            String msg = serverMessage != null ? serverMessage : "The inventory server encountered an internal error. Please try again later.";
            throw new ApiException(msg, status);
        }

        throw new ApiException(
                serverMessage != null ? serverMessage : "Unexpected server response (HTTP " + status + ").",
                status
        );
    }

    private String buildCacheKey(String fullUrl, boolean includeAuth) {
        String authScope = "anon";
        if (includeAuth && sessionContext.isAuthenticated() && sessionContext.getJwtToken() != null) {
            authScope = Integer.toHexString(sessionContext.getJwtToken().hashCode());
        }
        return authScope + "|" + fullUrl;
    }

    private String buildUrl(String path) {
        String normalized = (path == null || path.isBlank()) ? "/" : (path.startsWith("/") ? path : "/" + path);
        return baseUrl + normalized;
    }

    private JsonNode parseJsonNode(String body) throws ApiException {
        if (body == null || body.isBlank()) {
            throw new ApiException("Server returned an empty response.", 204);
        }
        try {
            JsonNode root = mapper.readTree(body);
            if (root != null && root.isObject() && root.has("data") && !root.has("token") && !root.has("accessToken")) {
                return root.get("data");
            }
            return root;
        } catch (IOException e) {
            throw new ApiException("Unable to read JSON response from the inventory server.", 500, false, e);
        }
    }

    private <T> T parseObject(String body, Class<T> type) throws ApiException {
        if (body == null || body.isBlank()) {
            throw new ApiException("Server returned an empty response.", 204);
        }
        try {
            JsonNode root = mapper.readTree(body);
            JsonNode target = unwrapDataNode(root);
            return mapper.treeToValue(target, type);
        } catch (IOException e) {
            throw new ApiException("Unexpected response format from the inventory server.", 500, false, e);
        }
    }

    private <T> T parseType(String body, TypeReference<T> typeRef) throws ApiException {
        if (body == null || body.isBlank()) {
            throw new ApiException("Server returned an empty response.", 204);
        }
        try {
            JsonNode root = mapper.readTree(body);
            JsonNode target = unwrapDataNode(root);
            return mapper.convertValue(target, typeRef);
        } catch (IOException | IllegalArgumentException e) {
            throw new ApiException("Unexpected response format from the inventory server.", 500, false, e);
        }
    }

    private <T> List<T> parseList(String body, Class<T> elementType) throws ApiException {
        if (body == null || body.isBlank()) {
            return List.of();
        }
        try {
            JsonNode root = mapper.readTree(body);
            JsonNode target = unwrapDataNode(root);
            if (target != null && target.isObject() && target.has("content") && target.get("content").isArray()) {
                target = target.get("content");
            }
            if (target == null || target.isNull()) {
                return List.of();
            }
            if (!target.isArray()) {
                throw new ApiException("Expected a list response from the inventory server.", 500);
            }
            List<T> items = new ArrayList<>(target.size());
            for (JsonNode node : target) {
                items.add(mapper.treeToValue(node, elementType));
            }
            return items;
        } catch (ApiException e) {
            throw e;
        } catch (IOException e) {
            throw new ApiException("Unexpected list response format from the inventory server.", 500, false, e);
        }
    }

    private JsonNode unwrapDataNode(JsonNode root) {
        if (root != null && root.isObject() && root.has("data") && root.size() <= 4
                && (root.has("success") || root.has("status") || root.has("message") || root.size() == 1)) {
            JsonNode data = root.get("data");
            if (data != null && !data.isNull()) {
                return data;
            }
        }
        return root;
    }

    private String extractErrorMessage(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            JsonNode node = mapper.readTree(body);
            if (node.isObject()) {
                for (String key : new String[]{"message", "detail", "error_description", "error"}) {
                    if (node.has(key) && node.get(key).isTextual()) {
                        String val = node.get(key).asText().trim();
                        if (!val.isBlank() && !val.equalsIgnoreCase("Bad Request") && !val.equalsIgnoreCase("Forbidden")) {
                            return val;
                        }
                    }
                }
                if (node.has("errors") && node.get("errors").isObject()) {
                    Map<String, String> fieldErrors = mapper.convertValue(node.get("errors"), new TypeReference<>() {});
                    if (!fieldErrors.isEmpty()) {
                        return String.join("; ", fieldErrors.values());
                    }
                }
            }
        } catch (Exception ignored) {
            if (body.length() < 180 && !body.startsWith("<")) {
                return body;
            }
        }
        return null;
    }
}
