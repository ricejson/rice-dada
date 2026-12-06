package com.rice.dada.model.dto.scoringresult;

import lombok.Data;
import lombok.EqualsAndHashCode;

/** 更新评分结果请求，字段约束与创建请求一致。 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ScoringResultUpdateRequest extends ScoringResultAddRequest {
    private static final long serialVersionUID = 1L;
}
