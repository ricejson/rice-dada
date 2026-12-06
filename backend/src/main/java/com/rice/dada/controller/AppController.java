package com.rice.dada.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rice.dada.common.BaseResponse;
import com.rice.dada.common.ResultUtils;
import com.rice.dada.model.dto.app.*;
import com.rice.dada.model.entity.*;
import com.rice.dada.service.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;

/** 应用接口。 */
@RestController
@RequestMapping("/apps")
@Tag(name = "应用")
public class AppController {
    @Resource
    private AppService appService;

    @Resource
    private UserService userService;

    @GetMapping
    public BaseResponse<Page<App>> listAppByPage(@RequestParam(defaultValue = "1") @Min(1) long current,
            @RequestParam(defaultValue = "12") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) @Size(max = 128) String search,
            @RequestParam(required = false) @Min(0) @Max(1) Integer appType,
            @RequestParam(defaultValue = "false") boolean mine, @RequestParam(defaultValue = "false") boolean manage,
            HttpServletRequest request) {
        User loginUser = userService.getLoginUserPermitNull(request);
        Page<App> appPage = appService.listAppByPage(current, pageSize, search, appType, mine, manage, loginUser);
        return ResultUtils.success(appPage);
    }

    @GetMapping("/{id}")
    public BaseResponse<App> getAppById(@PathVariable @Positive long id, HttpServletRequest request) {
        User loginUser = userService.getLoginUserPermitNull(request);
        App app = appService.getAppById(id, loginUser);
        return ResultUtils.success(app);
    }

    @PostMapping
    public BaseResponse<App> addApp(@Valid @RequestBody AppAddRequest appAddRequest, HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        App app = appService.addApp(appAddRequest, loginUser);
        return ResultUtils.success(app);
    }

    @PutMapping("/{id}")
    public BaseResponse<App> updateApp(@PathVariable @Positive long id,
            @Valid @RequestBody AppUpdateRequest appUpdateRequest, HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        App app = appService.updateApp(id, appUpdateRequest, loginUser);
        return ResultUtils.success(app);
    }

    @PostMapping("/{id}/review")
    public BaseResponse<App> reviewApp(@PathVariable @Positive long id,
            @Valid @RequestBody AppReviewRequest appReviewRequest, HttpServletRequest request) {
        User loginUser = userService.getLoginAdminUser(request);
        App app = appService.reviewApp(id, appReviewRequest, loginUser);
        return ResultUtils.success(app);
    }

    @DeleteMapping("/{id}")
    public BaseResponse<Boolean> deleteApp(@PathVariable @Positive long id, HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        appService.deleteApp(id, loginUser);
        return ResultUtils.success(true);
    }
}
