package com.rice.dada.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rice.dada.common.BaseResponse;
import com.rice.dada.common.ResultUtils;
import com.rice.dada.exception.BusinessException;
import com.rice.dada.model.dto.question.*;
import com.rice.dada.model.entity.*;
import com.rice.dada.model.vo.QuestionVO;
import com.rice.dada.service.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;

/** 题目接口。 */
@RestController
@RequestMapping("/questions")
@Tag(name = "题目")
public class QuestionController {
    @Resource
    private QuestionService questionService;

    @Resource
    private UserService userService;

    @GetMapping("/by-app/{appId}")
    public BaseResponse<QuestionVO> getQuestionByAppId(@PathVariable @Positive long appId, HttpServletRequest request) {
        User loginUser = userService.getLoginUserPermitNull(request);
        QuestionVO questionVO = questionService.getQuestionVOByAppId(appId, loginUser);
        return ResultUtils.success(questionVO);
    }

    @GetMapping
    public BaseResponse<Page<Question>> listQuestionByPage(@RequestParam(defaultValue = "1") @Min(1) long current,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize, HttpServletRequest request) {
        userService.getLoginAdminUser(request);
        Page<Question> questionPage = questionService.listQuestionByPage(current, pageSize);
        return ResultUtils.success(questionPage);
    }

    @PostMapping
    public BaseResponse<QuestionVO> addQuestion(@Valid @RequestBody QuestionAddRequest questionAddRequest,
            HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        QuestionVO questionVO = questionService.saveQuestion(null, questionAddRequest, loginUser);
        return ResultUtils.success(questionVO);
    }

    @PutMapping("/{id}")
    public BaseResponse<QuestionVO> updateQuestion(@PathVariable @Positive long id,
            @Valid @RequestBody QuestionUpdateRequest questionUpdateRequest, HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        QuestionVO questionVO = questionService.saveQuestion(id, questionUpdateRequest, loginUser);
        return ResultUtils.success(questionVO);
    }

    @DeleteMapping("/{id}")
    public BaseResponse<Boolean> deleteQuestion(@PathVariable @Positive long id, HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        questionService.deleteQuestion(id, loginUser);
        return ResultUtils.success(true);
    }

    @PostMapping("/ai/generate")
    public BaseResponse<QuestionVO> generateQuestion(@RequestBody QuestionGenerateRequest questionGenerateRequest,  HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        try {
            QuestionVO questionVO = questionService.generateQuestion(questionGenerateRequest, loginUser);
            return ResultUtils.success(questionVO);
        } catch (Exception e) {
            throw new BusinessException(50100, "AI 生成题目错误");
        }
    }
}
