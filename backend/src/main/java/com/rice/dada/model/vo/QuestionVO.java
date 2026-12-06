package com.rice.dada.model.vo;

import com.rice.dada.model.dto.question.QuestionContentDTO;
import java.io.Serializable;
import java.util.List;
import lombok.Data;

/** 应用题目视图；公开访问时不包含选项的分数和属性。 */
@Data
public class QuestionVO implements Serializable {
    private static final long serialVersionUID = 1L;
    private Long id;
    private Long appId;
    private Long userId;
    private List<QuestionContentDTO> questionContent;
}
