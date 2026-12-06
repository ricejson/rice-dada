package com.rice.dada.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("`scoring_result`")
public class ScoringResult extends BaseEntity {
    private String resultName;
    private String resultDesc;
    private String resultPicture;
    private String resultProp;
    private Integer resultScoreRange;
    private Long appId;
    private Long userId;
}
