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

import java.util.List;

/**
 * 自定义得分评分策略
 *
 * @author ricejson
 */
@ScoringStrategyConfig(appType = 0, scoringStrategy = 0)
@Component
public class CustomScoreScoringStrategy implements ScoringStrategy {

    @Resource
    private ScoringService scoringService;

    @Resource
    private QuestionService questionService;

    @Resource
    private ObjectMapper objectMapper;

    @Override
    public UserAnswer doScore(List<String> answers, App app, User loginUser) throws Exception {
        // 内部评分读取规则不要求答题用户拥有应用编辑权限。
        List<ScoringResult> scoringResults = scoringService.getScoringResultByAppId(app.getId());
        // 2. 获取题目列表
        Question question = questionService.getQuestionByAppId(app.getId());
        List<QuestionContentDTO> questionContents = questionService.getQuestionContent(question);
        // 3. 计算得分
        int totalScore = 0;
        for (int i = 0; i < questionContents.size(); i++) {
            QuestionContentDTO questionContent = questionContents.get(i);
            String answer = answers.get(i);
            for (QuestionOptionDTO questionOption : questionContent.getOptions()) {
                if (questionOption.getKey().equals(answer)) {
                    totalScore += questionOption.getScore();
                    break;
                }
            }
        }
        // 4. 排序返回匹配更符合的结果
        ScoringResult matchScoringResult = null;
        for (ScoringResult scoringResult : scoringResults) {
            Integer resultScoreRange = scoringResult.getResultScoreRange();
            if (resultScoreRange != null && totalScore >= resultScoreRange) {
                if (matchScoringResult == null || resultScoreRange > matchScoringResult.getResultScoreRange()) {
                    matchScoringResult = scoringResult;
                }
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
        userAnswer.setResultScore(totalScore);
        userAnswer.setUserId(loginUser.getId());
        return userAnswer;
    }
}
