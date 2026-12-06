package com.rice.dada.model.dto.question;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import lombok.Data;

/** 题目选项。 */
@Data
public class QuestionOptionDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank
    @Size(max = 16)
    private String key;

    @NotBlank
    @Size(max = 512)
    private String value;

    @Min(0)
    @Max(10000)
    private Integer score;

    @Size(max = 32)
    private String prop;
}
