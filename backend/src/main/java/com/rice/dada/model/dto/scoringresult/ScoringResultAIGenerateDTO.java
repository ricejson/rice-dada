package com.rice.dada.model.dto.scoringresult;

import lombok.Data;

/**
 * 评分结果 AI 生成
 * @author ricejson
 */
@Data
public class ScoringResultAIGenerateDTO {

    /**
     * 题目内容
     */
    private String title;

    /**
     * 用户答案
     */
    private String answer;
}
