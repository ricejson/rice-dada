package com.rice.dada.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("`user_answer`")
public class UserAnswer extends BaseEntity {
    private Long appId;
    private Integer appType;
    private Integer scoringStrategy;
    private String choices;
    private Long resultId;
    private String resultName;
    private String resultDesc;
    private String resultPicture;
    private Integer resultScore;
    private Long userId;
}
