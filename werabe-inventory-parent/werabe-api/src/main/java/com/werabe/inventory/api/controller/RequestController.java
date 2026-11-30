package com.werabe.inventory.api.controller;

import com.werabe.inventory.api.dto.common.OperationResponse;
import com.werabe.inventory.api.dto.request.InventoryRequestCreateRequest;
import com.werabe.inventory.api.dto.request.InventoryRequestResponse;
import com.werabe.inventory.api.dto.request.RequestActionRequest;
import com.werabe.inventory.api.service.RequestApiService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.util.List;

@RestController
@RequestMapping("/api/requests")
public class RequestController {

    private final RequestApiService requestApiService;

    public RequestController(RequestApiService requestApiService) {
        this.requestApiService = requestApiService;
    }

    @GetMapping
    public List<InventoryRequestResponse> getRequests() throws SQLException {
        return requestApiService.getRequests();
    }

    @GetMapping("/{id}")
    public InventoryRequestResponse getRequest(@PathVariable int id) throws SQLException {
        return requestApiService.getRequest(id);
    }

    @PostMapping
    public ResponseEntity<OperationResponse> submitRequest(
            @RequestBody InventoryRequestCreateRequest request) throws SQLException {
        return ResponseEntity.status(HttpStatus.CREATED).body(requestApiService.submitRequest(request));
    }

    @PostMapping("/{id}/approve")
    public OperationResponse approveRequest(@PathVariable int id,
                                            @RequestBody(required = false) RequestActionRequest request) throws SQLException {
        return requestApiService.approveRequest(id, request);
    }

    @PostMapping("/{id}/reject")
    public OperationResponse rejectRequest(@PathVariable int id,
                                           @RequestBody(required = false) RequestActionRequest request) throws SQLException {
        return requestApiService.rejectRequest(id, request);
    }

    @PostMapping("/{id}/complete")
    public OperationResponse completeRequest(@PathVariable int id,
                                             @RequestBody(required = false) RequestActionRequest request) throws SQLException {
        return requestApiService.completeRequest(id, request);
    }
}
