package com.rice.dada.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rice.dada.common.BaseResponse;
import com.rice.dada.common.ResultUtils;
import com.rice.dada.model.dto.scoringresult.*;
import com.rice.dada.model.entity.*;
import com.rice.dada.service.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import org.springframework.web.bind.annotation.*;

/** 评分策略接口。 */
@RestController
@RequestMapping("/scoring-results")
@Tag(name = "评分策略")
public class ScoringController {
    @Resource
    private ScoringService scoringService;

    @Resource
    private UserService userService;

    @GetMapping("/by-app/{appId}")
    public BaseResponse<List<ScoringResult>> listScoringResultByAppId(@PathVariable @Positive long appId,
            HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        List<ScoringResult> scoringResultList = scoringService.listScoringResultByAppId(appId, loginUser);
        return ResultUtils.success(scoringResultList);
    }

    @GetMapping
    public BaseResponse<Page<ScoringResult>> listScoringResultByPage(
            @RequestParam(defaultValue = "1") @Min(1) long current,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize, HttpServletRequest request) {
        userService.getLoginAdminUser(request);
        Page<ScoringResult> scoringResultPage = scoringService.listScoringResultByPage(current, pageSize);
        return ResultUtils.success(scoringResultPage);
    }

    @PostMapping
    public BaseResponse<ScoringResult> addScoringResult(
            @Valid @RequestBody ScoringResultAddRequest scoringResultAddRequest, HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        ScoringResult scoringResult = scoringService.saveScoringResult(null, scoringResultAddRequest, loginUser);
        return ResultUtils.success(scoringResult);
    }

    @PutMapping("/{id}")
    public BaseResponse<ScoringResult> updateScoringResult(@PathVariable @Positive long id,
            @Valid @RequestBody ScoringResultUpdateRequest scoringResultUpdateRequest, HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        ScoringResult scoringResult = scoringService.saveScoringResult(id, scoringResultUpdateRequest, loginUser);
        return ResultUtils.success(scoringResult);
    }

    @DeleteMapping("/{id}")
    public BaseResponse<Boolean> deleteScoringResult(@PathVariable @Positive long id, HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        scoringService.deleteScoringResult(id, loginUser);
        return ResultUtils.success(true);
    }
}
