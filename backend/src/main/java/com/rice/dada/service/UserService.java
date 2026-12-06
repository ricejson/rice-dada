package com.rice.dada.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rice.dada.model.dto.user.UserLoginRequest;
import com.rice.dada.model.dto.user.UserRegisterRequest;
import com.rice.dada.model.dto.user.UserUpdateRequest;
import com.rice.dada.model.entity.User;
import jakarta.servlet.http.HttpServletRequest;

/** 用户服务接口。 */
public interface UserService {

    User getLoginUserPermitNull(HttpServletRequest request);

    User getLoginUser(HttpServletRequest request);

    User getLoginAdminUser(HttpServletRequest request);

    boolean isAdmin(User user);

    User userRegister(UserRegisterRequest userRegisterRequest);

    User addUser(String userAccount, String userPassword, String userName, String userRole);

    User userLogin(UserLoginRequest userLoginRequest, HttpServletRequest request);

    Page<User> listUserByPage(long current, long pageSize, String search);

    User updateUser(long id, UserUpdateRequest userUpdateRequest);

    void deleteUser(long id, User loginUser);
}
