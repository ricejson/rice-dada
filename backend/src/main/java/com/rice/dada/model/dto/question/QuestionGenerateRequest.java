package com.rice.dada.model.dto.question;

import lombok.Data;

import java.io.Serializable;

/**
 * 题目AI生成请求
 * @author ricejson
 */
@Data
public class QuestionGenerateRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 应用id
     */
    private Long appId;

    /**
     * 题目数量
     */
    private Integer questionCount;

    /**
     * 选项数量
     */
    private Integer optionCount;
}
