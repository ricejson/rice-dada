package com.rice.dada.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rice.dada.common.BaseResponse;
import com.rice.dada.common.ResultUtils;
import com.rice.dada.model.dto.useranswer.UserAnswerAddRequest;
import com.rice.dada.model.entity.*;
import com.rice.dada.service.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;

/** 答题记录接口。 */
@RestController
@RequestMapping("/answers")
@Tag(name = "答题记录")
public class AnswerController {
    @Resource
    private AnswerService answerService;

    @Resource
    private UserService userService;

    @PostMapping
    public BaseResponse<UserAnswer> addUserAnswer(@Valid @RequestBody UserAnswerAddRequest userAnswerAddRequest,
            HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        UserAnswer userAnswer = answerService.addUserAnswer(userAnswerAddRequest, loginUser);
        return ResultUtils.success(userAnswer);
    }

    @GetMapping
    public BaseResponse<Page<UserAnswer>> listUserAnswerByPage(@RequestParam(defaultValue = "1") @Min(1) long current,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) @Positive Long appId, @RequestParam(defaultValue = "false") boolean manage,
            HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        Page<UserAnswer> userAnswerPage = answerService.listUserAnswerByPage(current, pageSize, appId, manage,
                loginUser);
        return ResultUtils.success(userAnswerPage);
    }

    @GetMapping("/{id}")
    public BaseResponse<UserAnswer> getUserAnswerById(@PathVariable @Positive long id, HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        UserAnswer userAnswer = answerService.getUserAnswerById(id, loginUser);
        return ResultUtils.success(userAnswer);
    }

    @DeleteMapping("/{id}")
    public BaseResponse<Boolean> deleteUserAnswer(@PathVariable @Positive long id, HttpServletRequest request) {
        User loginUser = userService.getLoginAdminUser(request);
        answerService.deleteUserAnswer(id, loginUser);
        return ResultUtils.success(true);
    }
}
