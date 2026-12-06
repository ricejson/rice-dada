package com.rice.dada.service.impl;

import static com.rice.dada.exception.BusinessException.require;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rice.dada.mapper.ScoringResultMapper;
import com.rice.dada.model.dto.scoringresult.ScoringResultAddRequest;
import com.rice.dada.model.entity.App;
import com.rice.dada.model.entity.ScoringResult;
import com.rice.dada.model.entity.User;
import com.rice.dada.service.*;
import jakarta.annotation.Resource;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.springframework.stereotype.Service;

/** 评分结果服务。 */
@Service
public class ScoringServiceImpl implements ScoringService {
    @Resource
    private ScoringResultMapper scoringResultMapper;

    @Resource
    private AppService appService;

    @Resource
    private QuestionService questionService;

    @Resource
    private ObjectMapper objectMapper;

    @Override
    public List<ScoringResult> getScoringResultByAppId(long appId) {
        LambdaQueryWrapper<ScoringResult> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(ScoringResult::getAppId, appId);
        queryWrapper.orderByDesc(ScoringResult::getResultScoreRange);
        return scoringResultMapper.selectList(queryWrapper);
    }

    @Override
    public List<ScoringResult> listScoringResultByAppId(long appId, User loginUser) {
        appService.getEditableApp(appId, loginUser);
        return getScoringResultByAppId(appId);
    }

    @Override
    public Page<ScoringResult> listScoringResultByPage(long current, long pageSize) {
        LambdaQueryWrapper<ScoringResult> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.orderByDesc(ScoringResult::getId);
        Page<ScoringResult> page = new Page<>(current, pageSize);
        Page<ScoringResult> scoringResultPage = scoringResultMapper.selectPage(page, queryWrapper);
        return scoringResultPage;
    }

    @Override
    public ScoringResult saveScoringResult(Long id, ScoringResultAddRequest scoringResultRequest, User loginUser) {
        Long appId = scoringResultRequest.getAppId();
        App app = appService.getEditableApp(appId, loginUser);
        Integer resultScoreRange = scoringResultRequest.getResultScoreRange();
        List<String> resultPropList = scoringResultRequest.getResultProp();
        if (app.getAppType() == 0) {
            require(resultScoreRange != null, 40000, "得分规则必须填写最低分数");
        } else {
            require(resultPropList != null && !resultPropList.isEmpty(), 40000, "测评规则必须填写不重复的结果属性");
            Set<String> resultPropSet = new HashSet<>(resultPropList);
            require(resultPropSet.size() == resultPropList.size(), 40000, "测评规则必须填写不重复的结果属性");
        }

        ScoringResult scoringResult;
        if (id == null) {
            scoringResult = new ScoringResult();
        } else {
            scoringResult = scoringResultMapper.selectById(id);
            require(scoringResult != null, 40400, "评分规则不存在");
            require(scoringResult.getAppId().equals(appId), 40000, "不能移动评分规则到其他应用");
        }
        List<ScoringResult> scoringResultList = getScoringResultByAppId(appId);
        require(scoringResultList.size() < 100 || id != null, 40000, "每个应用最多100条规则");
        if (resultPropList == null) {
            resultPropList = Collections.emptyList();
        }
        String resultPropJson = questionService.toJsonString(resultPropList);
        require(resultPropJson.length() <= 128, 40000, "属性集合 JSON 不能超过128个字符");
        for (ScoringResult existingScoringResult : scoringResultList) {
            if (existingScoringResult.getId().equals(id)) {
                continue;
            }
            boolean duplicate;
            if (app.getAppType() == 0) {
                duplicate = Objects.equals(existingScoringResult.getResultScoreRange(), resultScoreRange);
            } else {
                List<String> existingPropList = getResultPropList(existingScoringResult);
                Set<String> existingPropSet = new HashSet<>(existingPropList);
                Set<String> resultPropSet = new HashSet<>(resultPropList);
                duplicate = existingPropSet.equals(resultPropSet);
            }
            require(!duplicate, 40900, "该分数阈值或属性组合已存在");
        }

        scoringResult.setAppId(appId);
        if (id == null) {
            scoringResult.setUserId(loginUser.getId());
        }
        scoringResult.setResultName(scoringResultRequest.getResultName());
        scoringResult.setResultDesc(scoringResultRequest.getResultDesc());
        scoringResult.setResultPicture(scoringResultRequest.getResultPicture());
        scoringResult.setResultProp(resultPropJson);
        if (app.getAppType() == 0) {
            scoringResult.setResultScoreRange(resultScoreRange);
        } else {
            scoringResult.setResultScoreRange(null);
        }
        if (id == null) {
            scoringResultMapper.insert(scoringResult);
        } else {
            scoringResultMapper.updateById(scoringResult);
        }
        appService.resetAppReview(appId);
        return scoringResult;
    }

    @Override
    public List<String> getResultPropList(ScoringResult scoringResult) {
        try {
            String resultPropJson = scoringResult.getResultProp();
            TypeReference<List<String>> typeReference = new TypeReference<>() {
            };
            List<String> resultPropList = objectMapper.readValue(resultPropJson, typeReference);
            return resultPropList;
        } catch (Exception exception) {
            throw new IllegalStateException("评分属性异常", exception);
        }
    }

    @Override
    public void deleteScoringResult(long id, User loginUser) {
        ScoringResult scoringResult = scoringResultMapper.selectById(id);
        require(scoringResult != null, 40400, "评分规则不存在");
        Long appId = scoringResult.getAppId();
        appService.getEditableApp(appId, loginUser);
        scoringResultMapper.deleteById(id);
        appService.resetAppReview(appId);
    }
}
