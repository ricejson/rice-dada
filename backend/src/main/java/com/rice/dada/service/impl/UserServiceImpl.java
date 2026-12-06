package com.rice.dada.service.impl;

import static com.rice.dada.exception.BusinessException.require;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rice.dada.mapper.UserMapper;
import com.rice.dada.model.dto.user.UserLoginRequest;
import com.rice.dada.model.dto.user.UserRegisterRequest;
import com.rice.dada.model.dto.user.UserUpdateRequest;
import com.rice.dada.model.entity.User;
import com.rice.dada.service.*;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

/** 用户服务。 */
@Service
public class UserServiceImpl implements UserService {
    @Resource
    private UserMapper userMapper;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public User getLoginUserPermitNull(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object userIdAttribute = session.getAttribute("userId");
        if (!(userIdAttribute instanceof Long)) {
            return null;
        }
        Long userId = (Long) userIdAttribute;
        User user = userMapper.selectById(userId);
        if (user == null || "ban".equals(user.getUserRole())) {
            session.invalidate();
            return null;
        }
        return user;
    }

    @Override
    public User getLoginUser(HttpServletRequest request) {
        User loginUser = getLoginUserPermitNull(request);
        require(loginUser != null, 40100, "请先登录");
        return loginUser;
    }

    @Override
    public User getLoginAdminUser(HttpServletRequest request) {
        User loginUser = getLoginUser(request);
        boolean admin = isAdmin(loginUser);
        require(admin, 40300, "仅管理员可操作");
        return loginUser;
    }

    @Override
    public boolean isAdmin(User user) {
        return user != null && "admin".equals(user.getUserRole());
    }

    @Override
    public User userRegister(UserRegisterRequest userRegisterRequest) {
        String userAccount = userRegisterRequest.getUserAccount();
        String userPassword = userRegisterRequest.getUserPassword();
        String checkPassword = userRegisterRequest.getCheckPassword();
        require(userPassword.equals(checkPassword), 40000, "两次输入的密码不一致");
        User user = addUser(userAccount, userPassword, userAccount, "user");
        return user;
    }

    @Override
    public User addUser(String userAccount, String userPassword, String userName, String userRole) {
        validPasswordBytes(userPassword);
        String encryptedPassword = passwordEncoder.encode(userPassword);
        User user = new User();
        user.setUserAccount(userAccount);
        user.setUserPassword(encryptedPassword);
        user.setUserName(userName);
        user.setUserRole(userRole);
        userMapper.insert(user);
        return user;
    }

    @Override
    public User userLogin(UserLoginRequest userLoginRequest, HttpServletRequest request) {
        String userAccount = userLoginRequest.getUserAccount();
        String userPassword = userLoginRequest.getUserPassword();
        validPasswordBytes(userPassword);
        LambdaQueryWrapper<User> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(User::getUserAccount, userAccount);
        User user = userMapper.selectOne(queryWrapper);
        boolean passwordMatches = user != null && passwordEncoder.matches(userPassword, user.getUserPassword());
        require(passwordMatches, 40000, "账号或密码错误");
        require(!"ban".equals(user.getUserRole()), 40300, "账号已封禁");

        HttpSession oldSession = request.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }
        HttpSession session = request.getSession(true);
        session.setAttribute("userId", user.getId());
        return user;
    }

    private void validPasswordBytes(String userPassword) {
        int passwordByteLength = userPassword.getBytes(StandardCharsets.UTF_8).length;
        require(passwordByteLength <= 72, 40000, "密码的 UTF-8 编码长度不能超过72字节");
    }

    @Override
    public Page<User> listUserByPage(long current, long pageSize, String search) {
        LambdaQueryWrapper<User> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.and(search != null && !search.isBlank(), userQueryWrapper -> userQueryWrapper
                .like(User::getUserAccount, search).or().like(User::getUserName, search));
        queryWrapper.orderByDesc(User::getId);
        Page<User> page = new Page<>(current, pageSize);
        Page<User> userPage = userMapper.selectPage(page, queryWrapper);
        return userPage;
    }

    @Override
    public User updateUser(long id, UserUpdateRequest userUpdateRequest) {
        List<User> adminList = getAdminUsers();
        User user = userMapper.selectById(id);
        require(user != null, 40400, "用户不存在");
        String userRole = userUpdateRequest.getUserRole();
        boolean canChangeRole = !"admin".equals(user.getUserRole()) || "admin".equals(userRole) || adminList.size() > 1;
        require(canChangeRole, 40900, "必须保留至少一名管理员");
        user.setUserName(userUpdateRequest.getUserName());
        user.setUserAvatar(userUpdateRequest.getUserAvatar());
        user.setUserProfile(userUpdateRequest.getUserProfile());
        user.setUserRole(userRole);
        userMapper.updateById(user);
        return user;
    }

    @Override
    public void deleteUser(long id, User loginUser) {
        require(loginUser.getId() != id, 40000, "不能删除当前登录账号");
        List<User> adminList = getAdminUsers();
        User user = userMapper.selectById(id);
        require(user != null, 40400, "用户不存在");
        boolean canDeleteUser = !"admin".equals(user.getUserRole()) || adminList.size() > 1;
        require(canDeleteUser, 40900, "必须保留至少一名管理员");
        userMapper.deleteById(id);
    }

    private List<User> getAdminUsers() {
        LambdaQueryWrapper<User> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(User::getUserRole, "admin");
        queryWrapper.orderByAsc(User::getId);

        List<User> adminList = userMapper.selectList(queryWrapper);
        return adminList;
    }
}
