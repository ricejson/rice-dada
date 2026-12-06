package com.rice.dada.model.dto.app;

import lombok.Data;
import lombok.EqualsAndHashCode;

/** 更新应用请求，字段约束与创建请求一致。 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AppUpdateRequest extends AppAddRequest {
    private static final long serialVersionUID = 1L;
}
