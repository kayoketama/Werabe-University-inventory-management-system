package com.werabe.inventory.desktop;

import com.sun.net.httpserver.HttpServer;
import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.config.AppConfig;
import com.werabe.inventory.desktop.model.AuditLogDto;
import com.werabe.inventory.desktop.model.IssuedItemDto;
import com.werabe.inventory.desktop.model.ItemDto;
import com.werabe.inventory.desktop.model.ReturnedItemDto;
import com.werabe.inventory.desktop.model.StockTransactionDto;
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
import java.util.concurrent.atomic.AtomicInteger;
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
        AtomicInteger getCount = new AtomicInteger(0);
        server.createContext("/api/items", exchange -> {
            observedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            if ("GET".equals(exchange.getRequestMethod())) {
                getCount.incrementAndGet();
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

        // Second immediate GET uses short-TTL cache
        services.getInventoryService().getAllItems();
        assertEquals(1, getCount.get());

        // POST invalidates GET cache automatically
        ItemDto newItem = new ItemDto();
        newItem.setItemCode("WRU-002");
        newItem.setItemName("Epson Projector");
        newItem.setQuantity(4);
        newItem.setUnitPrice(new BigDecimal("32000"));
        ItemDto created = services.getInventoryService().createItem(newItem);
        assertEquals(2L, created.getId());

        services.getInventoryService().getAllItems();
        assertEquals(2, getCount.get());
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

    @Test
    void alignsStockIssuesReturnsAuditReportAndRequestApproveWithSpringBootApi() throws Exception {
        server.createContext("/api/stock", exchange -> respond(exchange, 200, """
                [{"transactionId": 7, "itemName": "A4 Paper", "transactionType": "STOCK_IN", "quantity": 25}]
                """));
        server.createContext("/api/issues", exchange -> respond(exchange, 200, """
                [{"issueId": 3, "itemId": 1, "itemName": "Laptop", "employeeId": 4, "employeeName": "Abebe", "quantity": 1, "status": "Issued"}]
                """));

        AtomicReference<String> returnRequestBody = new AtomicReference<>();
        server.createContext("/api/returns", exchange -> {
            if ("GET".equals(exchange.getRequestMethod())) {
                respond(exchange, 200, "[]");
            } else {
                returnRequestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                respond(exchange, 201, "{\"status\":\"SUCCESS\",\"message\":\"Recorded\"}");
            }
        });

        server.createContext("/api/audit-logs", exchange -> respond(exchange, 404, "{}"));
        server.createContext("/api/reports/audit-log", exchange -> respond(exchange, 200, """
                {
                  "reportType": "audit-log",
                  "headers": ["Date", "Time", "Username", "Action", "Description"],
                  "rows": [["2026-12-15", "09:30:00", "admin", "LOGIN", "User signed in"]],
                  "rowCount": 1
                }
                """));

        AtomicReference<String> approveMethod = new AtomicReference<>();
        server.createContext("/api/requests/9/approve", exchange -> {
            approveMethod.set(exchange.getRequestMethod());
            respond(exchange, 200, "{\"id\": 9, \"approvalStatus\": \"Approved\"}");
        });

        server.createContext("/api/health", exchange -> respond(exchange, 200, "{\"status\":\"UP\"}"));
        server.createContext("/api/health/db", exchange -> respond(exchange, 200, "{\"status\":\"UP\",\"database\":\"UP\"}"));

        List<StockTransactionDto> txs = services.getStockService().getTransactions();
        assertEquals(1, txs.size());
        assertEquals("A4 Paper", txs.get(0).getItemName());

        List<IssuedItemDto> issued = services.getAssetLifecycleService().getIssuedItems();
        assertEquals(1, issued.size());
        assertEquals(4L, issued.get(0).getEmployeeId());

        ReturnedItemDto ret = new ReturnedItemDto();
        ret.setIssueId(3L);
        ret.setReturnedByEmployeeId(4L);
        ret.setReturnDate("2026-12-15");
        ret.setConditionBefore("Good");
        ret.setConditionAfter("Good");
        ret.setRemarks("OK");
        services.getAssetLifecycleService().recordReturn(ret);
        assertTrue(returnRequestBody.get().contains("\"returnedBy\":4"));
        assertTrue(returnRequestBody.get().contains("\"conditionBeforeReturn\":\"Good\""));

        List<AuditLogDto> logs = services.getAuditService().getAuditLogs();
        assertEquals(1, logs.size());
        assertEquals("admin", logs.get(0).getUsername());
        assertEquals("LOGIN", logs.get(0).getAction());

        services.getRequestService().approve(9L, 5, "Approved");
        assertEquals("POST", approveMethod.get());

        var health = services.getApiClient().checkServerHealth();
        assertTrue(health.apiUp());
        assertTrue(health.dbUp());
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
