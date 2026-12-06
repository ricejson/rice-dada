package com.rice.dada.model.dto.useranswer;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.util.List;
import lombok.Data;

/** 创建答题记录请求。 */
@Data
public class UserAnswerAddRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotNull
    @Positive
    private Long appId;

    @NotNull
    @Size(min = 1, max = 100)
    private List<@NotBlank @Size(max = 16) String> choices;
}
