package com.rice.dada.model.dto.question;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.util.List;
import lombok.Data;

/** 创建题目请求。 */
@Data
public class QuestionAddRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotNull
    @Positive
    private Long appId;

    @NotNull
    @Size(min = 1, max = 100)
    private List<@NotNull @Valid QuestionContentDTO> questionContent;
}
