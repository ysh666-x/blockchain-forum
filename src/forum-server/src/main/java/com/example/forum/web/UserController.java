package com.example.forum.web;

import com.example.forum.common.ApiResponse;
import com.example.forum.dto.UserProfile;
import com.example.forum.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/by-wallet")
    public ApiResponse<UserProfile> byWallet(@RequestParam String address) {
        return ApiResponse.ok(userService.profileByWallet(address));
    }

    @GetMapping("/{id}")
    public ApiResponse<UserProfile> profile(@PathVariable long id) {
        return ApiResponse.ok(userService.profile(id));
    }
}
