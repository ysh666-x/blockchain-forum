package com.example.forum.web;

import com.example.forum.common.ApiResponse;
import com.example.forum.dto.FeedbackCreateRequest;
import com.example.forum.dto.FeedbackView;
import com.example.forum.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @PostMapping
    public ApiResponse<FeedbackView> submit(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody FeedbackCreateRequest request) {
        return ApiResponse.ok(feedbackService.submit(authorization, request));
    }

    @GetMapping("/mine")
    public ApiResponse<List<FeedbackView>> mine(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return ApiResponse.ok(feedbackService.listMine(authorization));
    }
}
