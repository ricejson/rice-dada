package com.rice.dada.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("`question`")
public class Question extends BaseEntity {
    private String questionContent;
    private Long appId;
    private Long userId;
}
