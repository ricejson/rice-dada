package com.rice.dada.scoring_strategy;

import com.rice.dada.model.entity.App;
import com.rice.dada.model.entity.User;
import com.rice.dada.model.entity.UserAnswer;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 评分策略执行器
 *
 * @author ricejson
 */
@Service
public class ScoringStrategyExecutor {

    @Resource
    private List<ScoringStrategy> scoringStrategyList;

    public UserAnswer doScore(List<String> answers, App app, User loginUser) throws Exception {
        Integer appType = app.getAppType();
        Integer scoringStrategy = app.getScoringStrategy();
        for (ScoringStrategy strategy : scoringStrategyList) {
            if (strategy.getClass().isAnnotationPresent(ScoringStrategyConfig.class)) {
                ScoringStrategyConfig strategyConfig = strategy.getClass().getAnnotation(ScoringStrategyConfig.class);
                if (appType.equals(strategyConfig.appType())
                        && scoringStrategy.equals(strategyConfig.scoringStrategy())) {
                    UserAnswer userAnswer = strategy.doScore(answers, app, loginUser);
                    return userAnswer;
                }
            }
        }
        return null;
    }
}
