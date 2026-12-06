package com.rice.dada.model.dto.question;

import lombok.Data;
import lombok.EqualsAndHashCode;

/** 更新题目请求，字段约束与创建请求一致。 */
@Data
@EqualsAndHashCode(callSuper = true)
public class QuestionUpdateRequest extends QuestionAddRequest {
    private static final long serialVersionUID = 1L;
}
