package com.rice.dada.model.dto.app;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import lombok.Data;

/** 应用审核请求。 */
@Data
public class AppReviewRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotNull
    @Min(1)
    @Max(2)
    private Integer reviewStatus;

    @Size(max = 512)
    private String reviewMessage;
}
