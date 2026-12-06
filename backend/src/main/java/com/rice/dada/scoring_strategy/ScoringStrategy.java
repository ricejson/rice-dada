package com.rice.dada.scoring_strategy;

import com.rice.dada.model.entity.App;
import com.rice.dada.model.entity.User;
import com.rice.dada.model.entity.UserAnswer;

import java.util.List;

/**
 * 评分策略实现
 *
 * @author ricejson
 */
public interface ScoringStrategy {

    UserAnswer doScore(List<String> answers, App app, User loginUser) throws Exception;
}
