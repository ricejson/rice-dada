package com.rice.dada.service.impl;

import static com.rice.dada.exception.BusinessException.require;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rice.dada.mapper.AppMapper;
import com.rice.dada.mapper.QuestionMapper;
import com.rice.dada.mapper.ScoringResultMapper;
import com.rice.dada.model.dto.app.AppAddRequest;
import com.rice.dada.model.dto.app.AppReviewRequest;
import com.rice.dada.model.dto.app.AppUpdateRequest;
import com.rice.dada.model.entity.App;
import com.rice.dada.model.entity.Question;
import com.rice.dada.model.entity.ScoringResult;
import com.rice.dada.model.entity.User;
import com.rice.dada.service.*;
import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;

/** 应用服务。 */
@Service
public class AppServiceImpl implements AppService {
    @Resource
    private AppMapper appMapper;

    @Resource
    private QuestionMapper questionMapper;

    @Resource
    private ScoringResultMapper scoringResultMapper;

    @Resource
    private UserService userService;

    @Override
    public boolean canEditApp(App app, User loginUser) {
        if (loginUser == null) {
            return false;
        }
        boolean admin = userService.isAdmin(loginUser);
        boolean owner = loginUser.getId().equals(app.getUserId());
        return admin || owner;
    }

    @Override
    public App getAppById(long id, User loginUser) {
        App app = appMapper.selectById(id);
        require(app != null, 40400, "应用不存在");
        boolean canView = app.getReviewStatus() == 1 || canEditApp(app, loginUser);
        require(canView, 40300, "该应用尚未通过审核");
        return app;
    }

    @Override
    public App getEditableApp(long id, User loginUser) {
        App app = getAppById(id, loginUser);
        boolean canEdit = canEditApp(app, loginUser);
        require(canEdit, 40300, "只能管理自己的应用");
        return app;
    }

    @Override
    public Page<App> listAppByPage(long current, long pageSize, String search, Integer appType, boolean mine,
            boolean manage, User loginUser) {
        require(!mine || loginUser != null, 40100, "请先登录");
        boolean canManage = !manage || userService.isAdmin(loginUser);
        require(canManage, 40300, "仅管理员可操作");
        Long userId = loginUser == null ? 0L : loginUser.getId();
        LambdaQueryWrapper<App> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(mine, App::getUserId, userId);
        queryWrapper.eq(!mine && !manage, App::getReviewStatus, 1);
        queryWrapper.eq(appType != null, App::getAppType, appType);
        queryWrapper.like(search != null && !search.isBlank(), App::getAppName, search);
        queryWrapper.orderByDesc(App::getId);
        Page<App> page = new Page<>(current, pageSize);
        Page<App> appPage = appMapper.selectPage(page, queryWrapper);
        return appPage;
    }

    @Override
    public App addApp(AppAddRequest appAddRequest, User loginUser) {
        App app = new App();
        fillApp(app, appAddRequest);
        app.setUserId(loginUser.getId());
        app.setReviewStatus(0);
        appMapper.insert(app);
        return app;
    }

    @Override
    public App updateApp(long id, AppUpdateRequest appUpdateRequest, User loginUser) {
        App app = getEditableApp(id, loginUser);
        if (!app.getAppType().equals(appUpdateRequest.getAppType())) {
            LambdaQueryWrapper<Question> questionQueryWrapper = Wrappers.lambdaQuery();
            questionQueryWrapper.eq(Question::getAppId, id);
            Long questionCount = questionMapper.selectCount(questionQueryWrapper);
            LambdaQueryWrapper<ScoringResult> scoringResultQueryWrapper = Wrappers.lambdaQuery();
            scoringResultQueryWrapper.eq(ScoringResult::getAppId, id);
            Long scoringResultCount = scoringResultMapper.selectCount(scoringResultQueryWrapper);
            require(questionCount == 0 && scoringResultCount == 0, 40900, "请先删除题目和评分规则，再修改应用类型");
        }
        fillApp(app, appUpdateRequest);
        appMapper.updateById(app);
        resetAppReview(id);
        App updatedApp = appMapper.selectById(id);
        return updatedApp;
    }

    private void fillApp(App app, AppAddRequest appRequest) {
        app.setAppName(appRequest.getAppName());
        app.setAppDesc(appRequest.getAppDesc());
        app.setAppIcon(appRequest.getAppIcon());
        app.setAppType(appRequest.getAppType());
        app.setScoringStrategy(appRequest.getScoringStrategy());
    }

    @Override
    public void resetAppReview(long id) {
        LambdaUpdateWrapper<App> updateWrapper = Wrappers.lambdaUpdate();
        updateWrapper.eq(App::getId, id);
        updateWrapper.set(App::getReviewStatus, 0);
        updateWrapper.set(App::getReviewMessage, null);
        updateWrapper.set(App::getReviewerId, null);
        updateWrapper.set(App::getReviewTime, null);
        updateWrapper.set(App::getUpdateTime, LocalDateTime.now());
        appMapper.update(null, updateWrapper);
    }

    @Override
    public App reviewApp(long id, AppReviewRequest appReviewRequest, User loginUser) {
        boolean admin = userService.isAdmin(loginUser);
        require(admin, 40300, "仅管理员可操作");
        App app = getEditableApp(id, loginUser);
        app.setReviewStatus(appReviewRequest.getReviewStatus());
        app.setReviewMessage(appReviewRequest.getReviewMessage());
        app.setReviewerId(loginUser.getId());
        app.setReviewTime(LocalDateTime.now());
        appMapper.updateById(app);
        return app;
    }

    @Override
    public void deleteApp(long id, User loginUser) {
        getEditableApp(id, loginUser);
        LambdaQueryWrapper<Question> questionQueryWrapper = Wrappers.lambdaQuery();
        questionQueryWrapper.eq(Question::getAppId, id);
        questionMapper.delete(questionQueryWrapper);
        LambdaQueryWrapper<ScoringResult> scoringResultQueryWrapper = Wrappers.lambdaQuery();
        scoringResultQueryWrapper.eq(ScoringResult::getAppId, id);
        scoringResultMapper.delete(scoringResultQueryWrapper);
        appMapper.deleteById(id);
        // 历史答题记录保存的是结果快照，删除应用时继续保留。
    }
}
