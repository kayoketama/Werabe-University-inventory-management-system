package com.werabe.inventory.api.controller;

import com.werabe.inventory.api.dto.common.OperationResponse;
import com.werabe.inventory.api.dto.issue.IssueRequest;
import com.werabe.inventory.api.dto.issue.IssueResponse;
import com.werabe.inventory.api.service.IssueApiService;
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
@RequestMapping("/api/issues")
public class IssueController {

    private final IssueApiService issueApiService;

    public IssueController(IssueApiService issueApiService) {
        this.issueApiService = issueApiService;
    }

    @GetMapping
    public List<IssueResponse> getIssues() throws SQLException {
        return issueApiService.getIssues();
    }

    @GetMapping("/{id}")
    public IssueResponse getIssue(@PathVariable int id) throws SQLException {
        return issueApiService.getIssue(id);
    }

    @PostMapping
    public ResponseEntity<OperationResponse> createIssue(@RequestBody IssueRequest request) throws SQLException {
        return ResponseEntity.status(HttpStatus.CREATED).body(issueApiService.createIssue(request));
    }
}
