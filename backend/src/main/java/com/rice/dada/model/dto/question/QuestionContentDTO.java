package com.rice.dada.model.dto.question;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.util.List;
import lombok.Data;

/** 题目内容。 */
@Data
public class QuestionContentDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank
    @Size(max = 512)
    private String title;

    @NotNull
    @Size(min = 2, max = 26)
    private List<@NotNull @Valid QuestionOptionDTO> options;
}
