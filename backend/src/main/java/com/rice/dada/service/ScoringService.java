package com.rice.dada.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rice.dada.model.dto.scoringresult.ScoringResultAddRequest;
import com.rice.dada.model.entity.ScoringResult;
import com.rice.dada.model.entity.User;
import java.util.List;

/** 评分结果服务接口。 */
public interface ScoringService {

    List<ScoringResult> getScoringResultByAppId(long appId);

    List<ScoringResult> listScoringResultByAppId(long appId, User loginUser);

    Page<ScoringResult> listScoringResultByPage(long current, long pageSize);

    ScoringResult saveScoringResult(Long id, ScoringResultAddRequest scoringResultRequest, User loginUser);

    List<String> getResultPropList(ScoringResult scoringResult);

    void deleteScoringResult(long id, User loginUser);
}
