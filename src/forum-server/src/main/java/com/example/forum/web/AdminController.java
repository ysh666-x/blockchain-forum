package com.example.forum.web;

import com.example.forum.common.ApiResponse;
import com.example.forum.dto.AdminCommentRequest;
import com.example.forum.dto.AdminCommentResponse;
import com.example.forum.dto.AdminInfoResponse;
import com.example.forum.dto.AdminLoginRequest;
import com.example.forum.dto.AdminLoginResponse;
import com.example.forum.dto.AdminPollCreateRequest;
import com.example.forum.dto.AdminPollResponse;
import com.example.forum.dto.AdminUserUpdateRequest;
import com.example.forum.dto.AdminUserView;
import com.example.forum.dto.FeedbackReplyRequest;
import com.example.forum.dto.FeedbackView;
import com.example.forum.dto.ReportStatusRequest;
import com.example.forum.dto.ReportView;
import com.example.forum.dto.AnnouncementRequest;
import com.example.forum.dto.AnnouncementResponse;
import com.example.forum.dto.PinRequest;
import com.example.forum.dto.PinResponse;
import com.example.forum.dto.WhitelistCreateRequest;
import com.example.forum.dto.InviteCodeUpdateRequest;
import com.example.forum.dto.InviteCodeUpdateResponse;
import com.example.forum.service.AdminService;
import com.example.forum.service.FeedbackService;
import com.example.forum.service.ReportService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final ReportService reportService;
    private final FeedbackService feedbackService;

    public AdminController(AdminService adminService, ReportService reportService, FeedbackService feedbackService) {
        this.adminService = adminService;
        this.reportService = reportService;
        this.feedbackService = feedbackService;
    }

    @PostMapping("/login")
    public ApiResponse<AdminLoginResponse> login(@Valid @RequestBody AdminLoginRequest request) {
        return ApiResponse.ok(adminService.login(request));
    }

    @GetMapping("/me")
    public ApiResponse<AdminInfoResponse> me(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return ApiResponse.ok(adminService.me(authorization));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        adminService.logout(authorization);
        return ApiResponse.ok(null);
    }

    @GetMapping("/users")
    public ApiResponse<List<AdminUserView>> users(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return ApiResponse.ok(adminService.listUsers(authorization));
    }

    @PutMapping("/users/{id}")
    public ApiResponse<AdminUserView> updateUser(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable long id,
            @Valid @RequestBody AdminUserUpdateRequest request) {
        return ApiResponse.ok(adminService.updateUser(authorization, id, request));
    }

    @PostMapping("/announcements")
    public ApiResponse<AnnouncementResponse> publishAnnouncement(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody AnnouncementRequest request) {
        return ApiResponse.ok(adminService.publishAnnouncement(authorization, request));
    }

    @PutMapping("/posts/{postId}/pin")
    public ApiResponse<PinResponse> setPostPinned(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable long postId,
            @Valid @RequestBody PinRequest request) {
        return ApiResponse.ok(adminService.setPostPinned(authorization, postId, request));
    }

    @PostMapping("/polls")
    public ApiResponse<AdminPollResponse> publishPoll(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody AdminPollCreateRequest request) {
        return ApiResponse.ok(adminService.publishPoll(authorization, request));
    }

    @GetMapping("/reports")
    public ApiResponse<List<ReportView>> reports(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return ApiResponse.ok(reportService.listAll(authorization));
    }

    @PutMapping("/reports/{id}")
    public ApiResponse<ReportView> updateReport(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable long id,
            @Valid @RequestBody ReportStatusRequest request) {
        return ApiResponse.ok(reportService.updateStatus(authorization, id, request.status()));
    }

    @GetMapping("/feedback")
    public ApiResponse<List<FeedbackView>> feedbackList(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return ApiResponse.ok(feedbackService.listAll(authorization));
    }

    @PutMapping("/feedback/{id}/reply")
    public ApiResponse<FeedbackView> replyFeedback(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable long id,
            @Valid @RequestBody FeedbackReplyRequest request) {
        return ApiResponse.ok(feedbackService.reply(authorization, id, request.reply()));
    }

    @PostMapping("/posts/{postId}/comments")
    public ApiResponse<AdminCommentResponse> addComment(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable long postId,
            @Valid @RequestBody AdminCommentRequest request) {
        return ApiResponse.ok(adminService.addComment(authorization, postId, request));
    }

    @PostMapping("/whitelist")
    public ApiResponse<AdminUserView> addWhitelist(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody WhitelistCreateRequest request) {
        return ApiResponse.ok(adminService.addWhitelist(authorization, request));
    }

    @DeleteMapping("/whitelist/{customerId}")
    public ApiResponse<Void> deleteWhitelist(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable long customerId) {
        adminService.deleteWhitelist(authorization, customerId);
        return ApiResponse.ok(null);
    }

    @PostMapping("/invite-code")
    public ApiResponse<InviteCodeUpdateResponse> updateInviteCode(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody InviteCodeUpdateRequest request) {
        return ApiResponse.ok(adminService.updateAllInviteCodes(authorization, request.inviteCode()));
    }
}
