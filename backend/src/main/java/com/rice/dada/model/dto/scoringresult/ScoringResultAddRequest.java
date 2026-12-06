package com.rice.dada.model.dto.scoringresult;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.util.List;
import lombok.Data;

/** 创建评分结果请求。 */
@Data
public class ScoringResultAddRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotNull
    @Positive
    private Long appId;

    @NotBlank
    @Size(max = 128)
    private String resultName;

    @Size(max = 4000)
    private String resultDesc;

    @Size(max = 1024)
    private String resultPicture;

    @Size(max = 16)
    private List<@NotBlank @Size(max = 32) String> resultProp;

    @Min(0)
    @Max(1000000)
    private Integer resultScoreRange;
}
