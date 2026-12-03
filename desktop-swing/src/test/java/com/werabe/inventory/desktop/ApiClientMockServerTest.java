package com.werabe.inventory.desktop;

import com.sun.net.httpserver.HttpServer;
import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.config.AppConfig;
import com.werabe.inventory.desktop.model.ItemDto;
import com.werabe.inventory.desktop.service.ServiceRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApiClientMockServerTest {

    private HttpServer server;
    private ServiceRegistry services;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.start();
        String baseUrl = "http://localhost:" + server.getAddress().getPort();
        services = new ServiceRegistry(AppConfig.forBaseUrl(baseUrl));
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void authenticatesAndSendsBearerTokenOnInventoryRequests() throws Exception {
        server.createContext("/api/auth/login", exchange -> {
            String json = """
                    {
                      "token": "mock-jwt-abc",
                      "user": {
                        "id": 10,
                        "username": "manager1",
                        "fullName": "Store Manager",
                        "role": "ROLE_INVENTORY_MANAGER"
                      }
                    }
                    """;
            respond(exchange, 200, json);
        });

        AtomicReference<String> observedAuth = new AtomicReference<>();
        server.createContext("/api/items", exchange -> {
            observedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            if ("GET".equals(exchange.getRequestMethod())) {
                String json = """
                        {
                          "content": [
                            {
                              "id": 1,
                              "itemCode": "WRU-001",
                              "itemName": "Dell Latitude 5430",
                              "quantity": 12,
                              "minStockLevel": 5,
                              "unit": "Piece",
                              "unitPrice": 45000
                            }
                          ]
                        }
                        """;
                respond(exchange, 200, json);
            } else if ("POST".equals(exchange.getRequestMethod())) {
                String json = """
                        {
                          "id": 2,
                          "itemCode": "WRU-002",
                          "itemName": "Epson Projector",
                          "quantity": 4,
                          "minStockLevel": 2,
                          "unit": "Piece",
                          "unitPrice": 32000
                        }
                        """;
                respond(exchange, 201, json);
            }
        });

        var session = services.getAuthService().login("manager1", "secret");
        assertEquals("manager1", session.getUsername());
        assertEquals("mock-jwt-abc", services.getSessionContext().getJwtToken());

        List<ItemDto> items = services.getInventoryService().getAllItems();
        assertEquals("Bearer mock-jwt-abc", observedAuth.get());
        assertEquals(1, items.size());
        assertEquals("WRU-001", items.get(0).getItemCode());

        ItemDto newItem = new ItemDto();
        newItem.setItemCode("WRU-002");
        newItem.setItemName("Epson Projector");
        newItem.setQuantity(4);
        newItem.setUnitPrice(new BigDecimal("32000"));
        ItemDto created = services.getInventoryService().createItem(newItem);
        assertEquals(2L, created.getId());
    }

    @Test
    void triggersUnauthorizedHandlerAndCleanMessageOn401() throws Exception {
        server.createContext("/api/auth/login", exchange ->
                respond(exchange, 200, "{\"token\":\"expired-jwt\",\"username\":\"staff1\",\"role\":\"STAFF\"}"));
        server.createContext("/api/items", exchange ->
                respond(exchange, 401, "{\"message\":\"JWT expired\"}"));

        AtomicBoolean handlerCalled = new AtomicBoolean(false);
        services.getApiClient().setUnauthorizedHandler(() -> handlerCalled.set(true));
        services.getAuthService().login("staff1", "pwd");

        ApiException ex = assertThrows(ApiException.class, () -> services.getInventoryService().getAllItems());
        assertEquals(401, ex.getStatusCode());
        assertEquals("JWT expired", ex.getMessage());
        assertTrue(handlerCalled.get());
    }

    private static void respond(com.sun.net.httpserver.HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
