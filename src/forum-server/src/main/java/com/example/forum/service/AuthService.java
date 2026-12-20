package com.example.forum.service;

import com.example.forum.common.BizException;
import com.example.forum.dto.LoginRequest;
import com.example.forum.dto.LoginResponse;
import com.example.forum.dto.NonceResponse;
import com.example.forum.dto.RegisterRequest;
import com.example.forum.dto.RegisterResponse;
import com.example.forum.dto.UserProfile;
import com.example.forum.model.CustomerAccount;
import com.example.forum.repository.AuthRepository;
import com.example.forum.repository.UserRepository;
import com.example.forum.repository.WhitelistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

@Service
public class AuthService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ChainService chainService;
    private final UserRepository userRepository;
    private final WhitelistRepository whitelistRepository;
    private final AuthRepository authRepository;
    private final UserService userService;

    public AuthService(ChainService chainService,
                       UserRepository userRepository,
                       WhitelistRepository whitelistRepository,
                       AuthRepository authRepository,
                       UserService userService) {
        this.chainService = chainService;
        this.userRepository = userRepository;
        this.whitelistRepository = whitelistRepository;
        this.authRepository = authRepository;
        this.userService = userService;
    }

    /** 白名单姓名 + 邀请码核验通过后，生成并分发钱包地址和私钥，地址只写入数据库 */
    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        String name = request.name() == null ? "" : request.name().trim();
        String inviteCode = request.inviteCode() == null ? "" : request.inviteCode().trim().toUpperCase();
        WhitelistRepository.WhitelistRow row = whitelistRepository.findMatch(name, inviteCode)
                .orElseThrow(() -> BizException.badRequest("姓名或邀请码不正确"));
        if (row.registered() == 1) {
            throw BizException.badRequest("该客户已注册，请直接登录");
        }

        ChainService.GeneratedWallet wallet = chainService.createWallet();
        LocalDateTime now = now();
        int bound = userRepository.bindWallet(row.customerId(), wallet.address(), now);
        if (bound == 0) {
            throw BizException.badRequest("该客户已绑定钱包，无法重复注册");
        }
        int marked = whitelistRepository.markRegistered(row.id(), now);
        if (marked == 0) {
            throw BizException.badRequest("该客户已注册，请直接登录");
        }
        // 加入合约白名单并转入少量测试币作为 gas；失败会抛异常并回滚上面的数据库修改
        chainService.authorizeWallet(wallet.address());
        return new RegisterResponse(wallet.address(), wallet.privateKey(), row.customerName());
    }

    /** 为已注册钱包签发一次性登录随机消息 */
    public NonceResponse createNonce(String rawAddress) {
        String address = normalizeAddress(rawAddress);
        CustomerAccount account = userRepository.findByWalletAddress(address)
                .orElseThrow(() -> BizException.badRequest("该钱包地址尚未注册，请先注册"));
        if (account.status() == null || account.status() != 1) {
            throw BizException.forbidden("该用户已被禁用");
        }
        String nonce = chainService.randomHex(16);
        LocalDateTime now = now();
        LocalDateTime expiresAt = now.plusMinutes(5);
        String message = "链上社区论坛登录\n钱包地址：" + address
                + "\n随机码：" + nonce
                + "\n签发时间：" + now.format(TIME_FMT);
        authRepository.createNonce(address, nonce, message, expiresAt, now);
        return new NonceResponse(nonce, message, 300);
    }

    /** 验证私钥对随机消息的签名，成功后发登录会话 token */
    @Transactional
    public LoginResponse login(LoginRequest request) {
        String address = normalizeAddress(request.walletAddress());
        CustomerAccount account = userRepository.findByWalletAddress(address)
                .orElseThrow(() -> BizException.badRequest("该钱包地址尚未注册，请先注册"));
        if (account.status() == null || account.status() != 1) {
            throw BizException.forbidden("该用户已被禁用");
        }
        AuthRepository.NonceRow nonceRow = authRepository.findLatestUnused(address)
                .orElseThrow(() -> BizException.badRequest("登录随机消息已失效，请重新获取"));
        LocalDateTime now = now();
        if (nonceRow.expiresAt().isBefore(now)) {
            throw BizException.badRequest("登录随机消息已过期，请重新获取");
        }
        boolean valid = chainService.verifyPersonalSignature(
                nonceRow.message(), request.signature().trim(), address);
        if (!valid) {
            throw BizException.badRequest("签名验证失败，请确认输入的是注册时下发的私钥");
        }
        if (authRepository.markNonceUsed(nonceRow.id()) == 0) {
            throw BizException.badRequest("登录随机消息已被使用，请重新获取");
        }
        String token = chainService.randomHex(32);
        authRepository.createSession(token, account.id(), now, now.plusDays(7));
        userRepository.updateLastLogin(account.id(), now);
        return new LoginResponse(token, userService.profile(account.id()));
    }

    public UserProfile me(String token) {
        long userId = requireUserId(token);
        return userService.profile(userId);
    }

    public void logout(String token) {
        authRepository.deleteSession(stripBearer(token));
    }

    public long requireUserId(String token) {
        String clean = stripBearer(token);
        if (clean == null || clean.isBlank()) {
            throw new BizException(401, "请先登录");
        }
        AuthRepository.SessionRow session = authRepository.findSession(clean)
                .orElseThrow(() -> new BizException(401, "登录已失效，请重新登录"));
        if (session.expiresAt().isBefore(now())) {
            authRepository.deleteSession(clean);
            throw new BizException(401, "登录已过期，请重新登录");
        }
        return session.userId();
    }

    public static String stripBearer(String header) {
        if (header == null) {
            return null;
        }
        String value = header.trim();
        if (value.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return value.substring(7).trim();
        }
        return value;
    }

    private String normalizeAddress(String raw) {
        String address = raw == null ? "" : raw.trim().toLowerCase();
        if (!address.matches("^0x[0-9a-f]{40}$")) {
            throw BizException.badRequest("钱包地址格式不正确");
        }
        return address;
    }

    private LocalDateTime now() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);
    }
}
