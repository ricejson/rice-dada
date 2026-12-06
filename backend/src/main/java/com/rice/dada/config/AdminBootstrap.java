package com.rice.dada.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.rice.dada.mapper.UserMapper;
import com.rice.dada.model.entity.User;
import com.rice.dada.service.UserService;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** 根据环境变量初始化管理员。 */
@Component
@Order(0)
public class AdminBootstrap implements CommandLineRunner {
    @Resource
    private UserService userService;

    @Resource
    private UserMapper userMapper;

    @Value("${rice.bootstrap-admin.account:}")
    private String adminAccount;

    @Value("${rice.bootstrap-admin.password:}")
    private String adminPassword;

    @Override
    public void run(String... args) {
        if (adminAccount.isBlank() && adminPassword.isBlank()) {
            return;
        }
        boolean validAccount = adminAccount.matches("[a-zA-Z0-9_]{4,32}");
        boolean validPassword = adminPassword.length() >= 8 && adminPassword.length() <= 72;
        if (!validAccount || !validPassword) {
            throw new IllegalArgumentException("管理员账号或密码不符合要求");
        }
        LambdaQueryWrapper<User> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(User::getUserRole, "admin");
        Long adminCount = userMapper.selectCount(queryWrapper);
        if (adminCount == 0) {
            userService.addUser(adminAccount, adminPassword, "管理员", "admin");
        }
    }
}
