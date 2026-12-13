package com.rice.dada.controller;

import ai.z.openapi.service.model.ModelData;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rice.dada.common.BaseResponse;
import com.rice.dada.common.ResultUtils;
import com.rice.dada.exception.BusinessException;
import com.rice.dada.model.dto.question.*;
import com.rice.dada.model.entity.*;
import com.rice.dada.model.vo.QuestionVO;
import com.rice.dada.service.*;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Scheduler;
import io.reactivex.rxjava3.schedulers.Schedulers;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** 题目接口。 */
@RestController
@RequestMapping("/questions")
@Tag(name = "题目")
public class QuestionController {
    @Resource
    private QuestionService questionService;

    @Resource
    private UserService userService;

    @Resource
    private Scheduler adminScheduler;

    @Resource
    private ObjectMapper objectMapper;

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

    /**
     * AI 生成题目流式输出接口
     * @param questionGenerateRequest
     * @param request
     * @return
     */
    @PostMapping("/ai/generate/sse")
    public SseEmitter generateQuestionSSE(@RequestBody QuestionGenerateRequest questionGenerateRequest,  HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        try {
            SseEmitter sseEmitter = new SseEmitter();
            Flowable<ModelData> flowable = questionService.generateQuestionSSE(questionGenerateRequest, loginUser);
            // 当 AI 返回能构成一道题的时候就输出
            // [{"title":"","options":[{"key":"","value":""}]}]
            // 左括号数
            AtomicInteger leftParentThesisCount = new AtomicInteger(0);
            // 当前题目
            StringBuilder builder = new StringBuilder();
            // 线程池隔离
            Scheduler scheduler = Schedulers.io();
            if (userService.isAdmin(loginUser)) {
                scheduler = adminScheduler;
            }
            flowable.observeOn(scheduler)
                .filter(data -> data != null
                    && data.getChoices() != null
                    && !data.getChoices().isEmpty()
                    && data.getChoices().get(0) != null
                    && data.getChoices().get(0).getDelta() != null
                    && data.getChoices().get(0).getDelta().getContent() != null)
                .map(modelData -> modelData.getChoices().get(0).getDelta().getContent())
                .map(str -> str.replaceAll("\\s", ""))
                .filter(StringUtils::hasText)
                .flatMapIterable(str -> {
                    char[] charArray = str.toCharArray();
                    List<Character> charList = new ArrayList<>();
                    for (char c : charArray) {
                        charList.add(c);
                    }
                    return charList;
                })
                .doOnNext(c -> {
                    if (c == '{') {
                        leftParentThesisCount.getAndAdd(1);
                        builder.append("{");
                    } else if (c == '}') {
                        leftParentThesisCount.getAndAdd(-1);
                        builder.append("}");
                    } else if (leftParentThesisCount.get() != 0){
                        builder.append(c);
                    }
                    if (leftParentThesisCount.get() == 0 && !builder.isEmpty()) {
                        TypeReference<QuestionContentDTO> typeReference = new TypeReference<>() {
                        };
                        QuestionContentDTO questionContentDTO = objectMapper.readValue(builder.toString(), typeReference);
                        sseEmitter.send(questionContentDTO);
                        builder.setLength(0);
                    }
                })
                .doOnComplete(sseEmitter::complete)
                .doOnError(sseEmitter::completeWithError)
                .subscribe();
            return sseEmitter;
        } catch (Exception e) {
            throw new BusinessException(50100, "AI 生成题目错误");
        }
    }
}
