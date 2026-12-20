package com.example.forum.service;

import com.example.forum.common.BizException;
import com.example.forum.common.PasswordHashUtil;
import com.example.forum.dto.AdminInfoResponse;
import com.example.forum.dto.AdminLoginRequest;
import com.example.forum.dto.AdminPollCreateRequest;
import com.example.forum.dto.AdminPollResponse;
import com.example.forum.dto.AdminLoginResponse;
import com.example.forum.dto.AdminCommentRequest;
import com.example.forum.dto.AdminCommentResponse;
import com.example.forum.dto.AdminUserUpdateRequest;
import com.example.forum.dto.AnnouncementRequest;
import com.example.forum.dto.AnnouncementResponse;
import com.example.forum.dto.PinRequest;
import com.example.forum.dto.PinResponse;
import com.example.forum.dto.WhitelistCreateRequest;
import com.example.forum.dto.AdminUserView;
import com.example.forum.dto.InviteCodeUpdateResponse;
import com.example.forum.repository.AdminRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

@Service
public class AdminService {

    private static final Logger log = LoggerFactory.getLogger(AdminService.class);

    private final AdminRepository adminRepository;
    private final ChainService chainService;

    public AdminService(AdminRepository adminRepository, ChainService chainService) {
        this.adminRepository = adminRepository;
        this.chainService = chainService;
    }

    @Transactional
    public AdminLoginResponse login(AdminLoginRequest request) {
        String username = request.username() == null ? "" : request.username().trim();
        AdminRepository.AdminRow admin = adminRepository.findAdminByUsername(username)
                .orElseThrow(() -> BizException.badRequest("管理员账号或密码不正确"));
        if (!PasswordHashUtil.matches(request.password(), admin.passwordHash())) {
            throw BizException.badRequest("管理员账号或密码不正确");
        }
        LocalDateTime now = now();
        String token = chainService.randomHex(32);
        adminRepository.createSession(token, admin.id(), now, now.plusHours(24));
        return new AdminLoginResponse(token, admin.username());
    }

    public AdminInfoResponse me(String authorization) {
        return new AdminInfoResponse(requireAdmin(authorization).username());
    }

    @Transactional
    public void logout(String authorization) {
        adminRepository.deleteSession(stripBearer(authorization));
    }

    public List<AdminUserView> listUsers(String authorization) {
        requireAdmin(authorization);
        return adminRepository.listUsers().stream().map(this::toView).toList();
    }

    @Transactional
    public AdminUserView updateUser(String authorization, long id, AdminUserUpdateRequest request) {
        requireAdmin(authorization);
        AdminRepository.AdminUserRow current = adminRepository.findUserById(id)
                .orElseThrow(() -> BizException.notFound("用户不存在"));

        String name = trim(request.name());
        String customerNo = trim(request.customerNo());
        String role = trim(request.role());
        String inviteCode = trim(request.inviteCode());
        String wallet = trim(request.walletAddress());
        if (name.isEmpty() || name.length() > 50) {
            throw BizException.badRequest("姓名不能为空且不能超过 50 个字符");
        }
        if (customerNo.isEmpty() || customerNo.length() > 20) {
            throw BizException.badRequest("客户编号不能为空且不能超过 20 个字符");
        }
        if (role.isEmpty() || role.length() > 20) {
            throw BizException.badRequest("角色不能为空且不能超过 20 个字符");
        }
        if (inviteCode.isEmpty() || inviteCode.length() > 40) {
            throw BizException.badRequest("邀请码不能为空且不能超过 40 个字符");
        }
        int status = request.status() != null && request.status() == 0 ? 0 : 1;
        int registered = request.registered() != null && request.registered() == 1 ? 1 : 0;

        String walletAddress;
        if (wallet.isEmpty()) {
            walletAddress = null;
        } else {
            if (!wallet.matches("^0x[0-9a-fA-F]{40}$")) {
                throw BizException.badRequest("钱包地址格式应为 0x 开头的 40 位十六进制");
            }
            walletAddress = wallet.toLowerCase();
        }

        if (adminRepository.countCustomerNoExcluding(customerNo, id) > 0) {
            throw BizException.badRequest("客户编号已被其他用户占用");
        }
        if (adminRepository.countWhitelistNameExcluding(name, current.id()) > 0) {
            throw BizException.badRequest("姓名已存在于其他白名单记录");
        }
        if (walletAddress != null && adminRepository.countWalletExcluding(walletAddress, id) > 0) {
            throw BizException.badRequest("钱包地址已被其他用户占用");
        }

        adminRepository.updateCustomerAccount(id, customerNo, name, role, status, walletAddress);
        adminRepository.updateWhitelistByCustomerId(current.id(), name, inviteCode, registered, now());

        String oldWallet = current.walletAddress();
        boolean walletChanged = !Objects.equals(lower(oldWallet), lower(walletAddress));
        if (walletChanged) {
            // 同步合约白名单：旧地址禁用，新地址启用；链节点暂时不可用不阻塞数据库修改
            try {
                if (oldWallet != null && !oldWallet.isBlank()) {
                    chainService.setAllowed(oldWallet, false);
                }
            } catch (Exception e) {
                log.warn("管理员修改钱包时移除旧地址白名单失败: {}", e.getMessage());
            }
            try {
                if (walletAddress != null) {
                    chainService.setAllowed(walletAddress, true);
                }
            } catch (Exception e) {
                log.warn("管理员修改钱包时添加新地址白名单失败: {}", e.getMessage());
            }
        }

        return toView(adminRepository.findUserById(id)
                .orElseThrow(() -> BizException.notFound("用户不存在")));
    }

    @Transactional
    public InviteCodeUpdateResponse updateAllInviteCodes(String authorization, String rawInviteCode) {
        requireAdmin(authorization);
        String inviteCode = trim(rawInviteCode);
        if (inviteCode.isEmpty() || inviteCode.length() > 40) {
            throw BizException.badRequest("邀请码不能为空且不能超过 40 个字符");
        }
        int updated = adminRepository.updateAllInviteCodes(inviteCode);
        return new InviteCodeUpdateResponse(updated, inviteCode);
    }

    public AnnouncementResponse publishAnnouncement(String authorization, AnnouncementRequest request) {
        requireAdmin(authorization);
        String title = trim(request.title());
        String content = trim(request.content());
        if (title.isEmpty() || title.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 150) {
            throw BizException.badRequest("公告标题不能为空且不能超过 150 字节");
        }
        if (content.isEmpty() || content.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 4500) {
            throw BizException.badRequest("公告正文不能为空且不能超过 4500 字节");
        }
        boolean pinned = request.pinned() != null && request.pinned();
        ChainService.PublishedPost published = chainService.publishAnnouncement(title, content, pinned);
        return new AnnouncementResponse(published.postId(), published.txHash(), published.pinned());
    }

    public AdminPollResponse publishPoll(String authorization, AdminPollCreateRequest request) {
        requireAdmin(authorization);
        String title = trim(request.title());
        String content = trim(request.content());
        if (title.isEmpty() || title.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 150) {
            throw BizException.badRequest("投票标题不能为空且不能超过 150 字节");
        }
        if (content.isEmpty() || content.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 4500) {
            throw BizException.badRequest("投票说明不能为空且不能超过 4500 字节");
        }
        if (request.options() == null || request.options().size() < 2 || request.options().size() > 6) {
            throw BizException.badRequest("投票选项数量需在 2 到 6 个之间");
        }
        java.util.List<String> options = new java.util.ArrayList<>();
        for (String raw : request.options()) {
            String opt = trim(raw);
            if (opt.isEmpty() || opt.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 100) {
                throw BizException.badRequest("投票选项不能为空且不能超过 100 字节");
            }
            options.add(opt);
        }
        long nowSeconds = System.currentTimeMillis() / 1000L;
        Long endTime = request.endTime();
        if (endTime == null || endTime <= nowSeconds + 30) {
            throw BizException.badRequest("投票结束时间必须晚于当前时间");
        }
        ChainService.PublishedPost published = chainService.publishPoll(title, content, options, endTime);
        return new AdminPollResponse(published.postId(), published.txHash(), endTime);
    }

    public AdminCommentResponse addComment(String authorization, long postId, AdminCommentRequest request) {
        requireAdmin(authorization);
        String content = trim(request.content());
        if (content.isEmpty() || content.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 1500) {
            throw BizException.badRequest("评论不能为空且不能超过 1500 字节");
        }
        long replyToId = request.replyToId() == null ? 0L : request.replyToId();
        if (replyToId < 0) {
            throw BizException.badRequest("回复目标不正确");
        }
        ChainService.AdminComment created = chainService.publishAdminComment(postId, content, replyToId);
        return new AdminCommentResponse(postId, created.commentId(), replyToId, created.txHash());
    }

    public PinResponse setPostPinned(String authorization, long postId, PinRequest request) {
        requireAdmin(authorization);
        boolean pinned = request.pinned() != null && request.pinned();
        String txHash = chainService.setPinned(postId, pinned);
        return new PinResponse(postId, pinned, txHash);
    }

    @Transactional
    public AdminUserView addWhitelist(String authorization, WhitelistCreateRequest request) {
        requireAdmin(authorization);
        String name = trim(request.name());
        String role = trim(request.role());
        String inviteCode = trim(request.inviteCode());
        String customerNo = trim(request.customerNo());
        if (name.isEmpty() || name.length() > 50) {
            throw BizException.badRequest("姓名不能为空且不能超过 50 个字符");
        }
        if (role.isEmpty()) {
            role = "普通用户";
        }
        if (role.length() > 20) {
            throw BizException.badRequest("角色不能超过 20 个字符");
        }
        if (inviteCode.isEmpty() || inviteCode.length() > 40) {
            throw BizException.badRequest("邀请码不能为空且不能超过 40 个字符");
        }
        if ("系统管理员".equals(name)) {
            throw BizException.badRequest("该名称为系统保留，请更换姓名");
        }
        if (adminRepository.countWhitelistName(name) > 0) {
            throw BizException.badRequest("该姓名已存在于白名单中");
        }
        if (customerNo.isEmpty()) {
            customerNo = adminRepository.nextCustomerNo();
        } else {
            if (customerNo.length() > 20) {
                throw BizException.badRequest("客户编号不能超过 20 个字符");
            }
            if (adminRepository.countCustomerNoExcluding(customerNo, 0L) > 0) {
                throw BizException.badRequest("客户编号已存在");
            }
        }
        long id = adminRepository.insertCustomerAccount(customerNo, name, role);
        adminRepository.insertWhitelist(id, name, inviteCode, now());
        return toView(adminRepository.findUserById(id)
                .orElseThrow(() -> BizException.notFound("用户不存在")));
    }

    @Transactional
    public void deleteWhitelist(String authorization, long customerId) {
        requireAdmin(authorization);
        AdminRepository.AdminUserRow current = adminRepository.findUserById(customerId)
                .orElseThrow(() -> BizException.notFound("用户不存在"));
        if (adminRepository.countWhitelistByCustomerId(customerId) == 0) {
            throw BizException.notFound("白名单记录不存在");
        }
        String oldWallet = current.walletAddress();
        adminRepository.deleteCustomerCascade(customerId, oldWallet);
        if (oldWallet != null && !oldWallet.isBlank()) {
            try {
                chainService.setAllowed(oldWallet, false);
            } catch (Exception e) {
                log.warn("删除白名单时禁用链上地址失败: {}", e.getMessage());
            }
        }
    }

    public AdminRepository.AdminRow requireAdmin(String authorization) {
        String token = stripBearer(authorization);
        if (token == null || token.isBlank()) {
            throw new BizException(401, "请先登录管理员后台");
        }
        AdminRepository.AdminSessionRow session = adminRepository.findSession(token)
                .orElseThrow(() -> new BizException(401, "管理员登录已失效，请重新登录"));
        LocalDateTime now = now();
        if (session.expiresAt().isBefore(now)) {
            adminRepository.deleteSession(token);
            throw new BizException(401, "管理员登录已过期，请重新登录");
        }
        return adminRepository.findAdminById(session.adminId())
                .orElseThrow(() -> new BizException(401, "管理员账号不存在"));
    }

    private AdminUserView toView(AdminRepository.AdminUserRow row) {
        return new AdminUserView(
                row.id(),
                row.customerNo(),
                row.customerName(),
                row.role(),
                row.status() == null ? 1 : row.status(),
                row.walletAddress(),
                row.lastLoginAt(),
                row.createdAt(),
                row.inviteCode() == null ? "" : row.inviteCode(),
                row.registered() == null ? 0 : row.registered());
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static String lower(String value) {
        return value == null ? null : value.trim().toLowerCase();
    }

    private static String stripBearer(String header) {
        if (header == null) {
            return null;
        }
        String value = header.trim();
        if (value.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return value.substring(7).trim();
        }
        return value;
    }

    private static LocalDateTime now() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);
    }
}
