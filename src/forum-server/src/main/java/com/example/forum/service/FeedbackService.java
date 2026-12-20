package com.example.forum.service;

import com.example.forum.common.BizException;
import com.example.forum.dto.FeedbackCreateRequest;
import com.example.forum.dto.FeedbackView;
import com.example.forum.repository.FeedbackRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final AuthService authService;
    private final AdminService adminService;

    public FeedbackService(FeedbackRepository feedbackRepository, AuthService authService, AdminService adminService) {
        this.feedbackRepository = feedbackRepository;
        this.authService = authService;
        this.adminService = adminService;
    }

    @Transactional
    public FeedbackView submit(String authorization, FeedbackCreateRequest request) {
        long userId = authService.requireUserId(authorization);
        String content = request.content() == null ? "" : request.content().trim();
        if (content.isEmpty() || content.length() > 1000) {
            throw BizException.badRequest("反馈内容不能为空且不能超过 1000 字");
        }
        String contact = request.contact() == null ? "" : request.contact().trim();
        if (contact.length() > 100) {
            throw BizException.badRequest("联系方式不能超过 100 字");
        }
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);
        long id = feedbackRepository.insert(userId, content, contact.isEmpty() ? null : contact, now);
        return feedbackRepository.findById(id)
                .orElseThrow(() -> BizException.badRequest("反馈提交失败"));
    }

    public List<FeedbackView> listMine(String authorization) {
        long userId = authService.requireUserId(authorization);
        return feedbackRepository.findByUser(userId);
    }

    public List<FeedbackView> listAll(String authorization) {
        adminService.requireAdmin(authorization);
        return feedbackRepository.listAll();
    }

    @Transactional
    public FeedbackView reply(String authorization, long id, String rawReply) {
        adminService.requireAdmin(authorization);
        String reply = rawReply == null ? "" : rawReply.trim();
        if (reply.isEmpty() || reply.length() > 1000) {
            throw BizException.badRequest("回复内容不能为空且不能超过 1000 字");
        }
        int updated = feedbackRepository.reply(id, reply, LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS));
        if (updated == 0) {
            throw BizException.notFound("反馈记录不存在");
        }
        return feedbackRepository.findById(id).orElseThrow(() -> BizException.notFound("反馈记录不存在"));
    }
}
