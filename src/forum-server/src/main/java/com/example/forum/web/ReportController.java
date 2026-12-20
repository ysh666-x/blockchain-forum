package com.example.forum.web;

import com.example.forum.common.ApiResponse;
import com.example.forum.dto.ReportCreateRequest;
import com.example.forum.dto.ReportView;
import com.example.forum.service.ReportService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @PostMapping
    public ApiResponse<ReportView> submit(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody ReportCreateRequest request) {
        return ApiResponse.ok(reportService.submit(authorization, request));
    }
}
