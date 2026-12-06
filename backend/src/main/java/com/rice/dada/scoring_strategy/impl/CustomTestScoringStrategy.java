package com.rice.dada.scoring_strategy.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rice.dada.model.dto.question.QuestionContentDTO;
import com.rice.dada.model.dto.question.QuestionOptionDTO;
import com.rice.dada.model.entity.*;
import com.rice.dada.scoring_strategy.ScoringStrategy;
import com.rice.dada.scoring_strategy.ScoringStrategyConfig;
import com.rice.dada.service.QuestionService;
import com.rice.dada.service.ScoringService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 自定义测评类评分策略
 *
 * @author ricejson
 */
@ScoringStrategyConfig(appType = 1, scoringStrategy = 0)
@Component
public class CustomTestScoringStrategy implements ScoringStrategy {

    @Resource
    private ScoringService scoringService;

    @Resource
    private QuestionService questionService;

    @Resource
    private ObjectMapper objectMapper;

    @Override
    public UserAnswer doScore(List<String> answers, App app, User loginUser) throws Exception {
        // 1. 筛选该应用设置的所有评分规则
        List<ScoringResult> scoringResults = scoringService.getScoringResultByAppId(app.getId());
        // 2. 获取题目列表
        Question question = questionService.getQuestionByAppId(app.getId());
        List<QuestionContentDTO> questionContents = questionService.getQuestionContent(question);
        // 3. 计算属性集的个数
        Map<String, Integer> propCountMap = new HashMap<>();
        for (int i = 0; i < questionContents.size(); i++) {
            QuestionContentDTO questionContent = questionContents.get(i);
            String answer = answers.get(i);
            for (QuestionOptionDTO questionOption : questionContent.getOptions()) {
                if (questionOption.getKey().equals(answer)) {
                    propCountMap.put(questionOption.getProp(),
                            propCountMap.getOrDefault(questionOption.getProp(), 0) + 1);
                    break;
                }
            }
        }
        // 4. 排序返回匹配更符合的结果
        ScoringResult matchScoringResult = null;
        int maxMatchScore = -1;
        for (ScoringResult scoringResult : scoringResults) {
            List<String> propList = scoringService.getResultPropList(scoringResult);
            int score = propList.stream().mapToInt(prop -> propCountMap.getOrDefault(prop, 0)).sum();
            if (maxMatchScore < score) {
                matchScoringResult = scoringResult;
                maxMatchScore = score;
            }
        }
        if (matchScoringResult == null) {
            return null;
        }
        UserAnswer userAnswer = new UserAnswer();
        userAnswer.setAppId(app.getId());
        userAnswer.setAppType(app.getAppType());
        userAnswer.setScoringStrategy(app.getScoringStrategy());
        userAnswer.setResultId(matchScoringResult.getId());
        userAnswer.setResultName(matchScoringResult.getResultName());
        userAnswer.setResultDesc(matchScoringResult.getResultDesc());
        userAnswer.setResultPicture(matchScoringResult.getResultPicture());
        String choicesJson = objectMapper.writeValueAsString(answers);
        userAnswer.setChoices(choicesJson);
        userAnswer.setUserId(loginUser.getId());
        return userAnswer;
    }
}
