package com.rice.dada.model.dto.app;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import lombok.Data;

/** 创建应用请求。 */
@Data
public class AppAddRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank
    @Size(max = 128)
    private String appName;

    @Size(max = 2048)
    private String appDesc;

    @Size(max = 1024)
    private String appIcon;

    @NotNull
    @Min(0)
    @Max(1)
    private Integer appType;

    @NotNull
    @Min(0)
    @Max(1)
    private Integer scoringStrategy;
}
