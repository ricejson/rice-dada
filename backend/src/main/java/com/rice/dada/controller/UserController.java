package com.rice.dada.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rice.dada.common.BaseResponse;
import com.rice.dada.common.ResultUtils;
import com.rice.dada.model.dto.user.*;
import com.rice.dada.model.entity.*;
import com.rice.dada.service.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;

/** 用户接口。 */
@RestController
@RequestMapping("/users")
@Tag(name = "用户")
public class UserController {
    @Resource
    private UserService userService;

    @PostMapping("/register")
    public BaseResponse<User> userRegister(@Valid @RequestBody UserRegisterRequest userRegisterRequest) {
        User user = userService.userRegister(userRegisterRequest);
        return ResultUtils.success(user);
    }

    @PostMapping("/login")
    public BaseResponse<User> userLogin(@Valid @RequestBody UserLoginRequest userLoginRequest,
            HttpServletRequest request) {
        User loginUser = userService.userLogin(userLoginRequest, request);
        return ResultUtils.success(loginUser);
    }

    @PostMapping("/logout")
    public BaseResponse<Boolean> userLogout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResultUtils.success(true);
    }

    @GetMapping("/me")
    public BaseResponse<User> getLoginUser(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        return ResultUtils.success(loginUser);
    }

    @GetMapping
    public BaseResponse<Page<User>> listUserByPage(@RequestParam(defaultValue = "1") @Min(1) long current,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) @Size(max = 128) String search, HttpServletRequest request) {
        userService.getLoginAdminUser(request);
        Page<User> userPage = userService.listUserByPage(current, pageSize, search);
        return ResultUtils.success(userPage);
    }

    @PostMapping
    public BaseResponse<User> addUser(@Valid @RequestBody UserAddRequest userAddRequest, HttpServletRequest request) {
        userService.getLoginAdminUser(request);
        String userAccount = userAddRequest.getUserAccount();
        String userPassword = userAddRequest.getUserPassword();
        String userName = userAddRequest.getUserName();
        String userRole = userAddRequest.getUserRole();
        User user = userService.addUser(userAccount, userPassword, userName, userRole);
        return ResultUtils.success(user);
    }

    @PutMapping("/{id}")
    public BaseResponse<User> updateUser(@PathVariable @Positive long id,
            @Valid @RequestBody UserUpdateRequest userUpdateRequest, HttpServletRequest request) {
        userService.getLoginAdminUser(request);
        User user = userService.updateUser(id, userUpdateRequest);
        return ResultUtils.success(user);
    }

    @DeleteMapping("/{id}")
    public BaseResponse<Boolean> deleteUser(@PathVariable @Positive long id, HttpServletRequest request) {
        User loginUser = userService.getLoginAdminUser(request);
        userService.deleteUser(id, loginUser);
        return ResultUtils.success(true);
    }
}
