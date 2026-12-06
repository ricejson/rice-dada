package com.rice.dada.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("`app`")
public class App extends BaseEntity {
    private String appName;
    private String appDesc;
    private String appIcon;
    private Integer appType;
    private Integer scoringStrategy;
    private Integer reviewStatus;
    private String reviewMessage;
    private Long reviewerId;
    private java.time.LocalDateTime reviewTime;
    private Long userId;
}
