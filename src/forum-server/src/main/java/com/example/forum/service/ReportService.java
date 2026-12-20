package com.example.forum.service;

import com.example.forum.common.BizException;
import com.example.forum.dto.ReportCreateRequest;
import com.example.forum.dto.ReportView;
import com.example.forum.repository.ReportRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class ReportService {

    private final ReportRepository reportRepository;
    private final AuthService authService;
    private final AdminService adminService;

    public ReportService(ReportRepository reportRepository, AuthService authService, AdminService adminService) {
        this.reportRepository = reportRepository;
        this.authService = authService;
        this.adminService = adminService;
    }

    @Transactional
    public ReportView submit(String authorization, ReportCreateRequest request) {
        long reporterId = authService.requireUserId(authorization);
        String targetType = request.targetType() == null ? "" : request.targetType().trim().toUpperCase();
        if (!"POST".equals(targetType) && !"COMMENT".equals(targetType)) {
            throw BizException.badRequest("举报类型只能是 POST 或 COMMENT");
        }
        long postId = request.postId() == null ? 0L : request.postId();
        if (postId <= 0) {
            throw BizException.badRequest("缺少帖子编号");
        }
        Long commentId = null;
        if ("COMMENT".equals(targetType)) {
            commentId = request.commentId();
            if (commentId == null || commentId <= 0) {
                throw BizException.badRequest("缺少评论编号");
            }
        }
        String reason = request.reason() == null ? "" : request.reason().trim();
        if (reason.isEmpty() || reason.length() > 50) {
            throw BizException.badRequest("请选择或填写举报原因（不超过 50 字）");
        }
        String detail = request.detail() == null ? "" : request.detail().trim();
        if (detail.length() > 300) {
            throw BizException.badRequest("补充说明不能超过 300 字");
        }
        long id = reportRepository.insert(targetType, postId, commentId, reporterId, reason,
                detail.isEmpty() ? null : detail, LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS));
        return reportRepository.findById(id)
                .orElseThrow(() -> BizException.badRequest("举报提交失败"));
    }

    public List<ReportView> listAll(String authorization) {
        adminService.requireAdmin(authorization);
        return reportRepository.listAll();
    }

    @Transactional
    public ReportView updateStatus(String authorization, long id, String rawStatus) {
        adminService.requireAdmin(authorization);
        String status = rawStatus == null ? "" : rawStatus.trim().toUpperCase();
        if (!"RESOLVED".equals(status) && !"IGNORED".equals(status)) {
            throw BizException.badRequest("处理状态只能是 RESOLVED 或 IGNORED");
        }
        int updated = reportRepository.updateStatus(id, status, LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS));
        if (updated == 0) {
            throw BizException.notFound("举报记录不存在");
        }
        return reportRepository.findById(id).orElseThrow(() -> BizException.notFound("举报记录不存在"));
    }
}
