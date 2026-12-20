package com.example.forum.service;

import com.example.forum.common.BizException;
import com.example.forum.dto.AuthorView;
import com.example.forum.dto.UserProfile;
import com.example.forum.model.CustomerAccount;
import com.example.forum.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final ChainService chainService;

    public UserService(UserRepository userRepository, ChainService chainService) {
        this.userRepository = userRepository;
        this.chainService = chainService;
    }

    public CustomerAccount require(long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> BizException.notFound("用户不存在"));
    }

    public CustomerAccount requireActive(long id) {
        CustomerAccount account = require(id);
        if (account.status() == null || account.status() != 1) {
            throw BizException.forbidden("该用户已被禁用，无法发言");
        }
        return account;
    }

    public AuthorView toAuthor(CustomerAccount account) {
        return new AuthorView(account.id(), account.customerName(), account.walletAddress());
    }

    public AuthorView fallbackAuthor(long id) {
        return new AuthorView(id, "未知用户", null);
    }

    public Map<Long, CustomerAccount> mapByIds(Collection<Long> ids) {
        List<Long> distinct = ids.stream().filter(java.util.Objects::nonNull).distinct().toList();
        return userRepository.findAllById(distinct).stream()
                .collect(Collectors.toMap(CustomerAccount::id, Function.identity()));
    }

    public UserProfile profile(long id) {
        CustomerAccount account = require(id);
        long postCount = 0L;
        long commentCount = 0L;
        String wallet = account.walletAddress();
        if (wallet != null && !wallet.isBlank()) {
            postCount = chainService.getAuthorPostCount(wallet);
            commentCount = chainService.getAuthorCommentCount(wallet);
        }
        return new UserProfile(
                account.id(),
                account.customerNo(),
                account.customerName(),
                account.role(),
                account.walletAddress(),
                account.createdAt(),
                postCount,
                commentCount
        );
    }

    public UserProfile profileByWallet(String address) {
        CustomerAccount account = userRepository.findByWalletAddress(address)
                .orElseThrow(() -> BizException.notFound("用户不存在"));
        return profile(account.id());
    }
}
