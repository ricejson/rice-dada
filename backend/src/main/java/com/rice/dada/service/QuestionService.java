package com.rice.dada.service;

import ai.z.openapi.service.model.ModelData;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rice.dada.model.dto.question.QuestionAddRequest;
import com.rice.dada.model.dto.question.QuestionContentDTO;
import com.rice.dada.model.dto.question.QuestionGenerateRequest;
import com.rice.dada.model.entity.Question;
import com.rice.dada.model.entity.User;
import com.rice.dada.model.vo.QuestionVO;
import io.reactivex.rxjava3.core.Flowable;

import java.util.List;

/** 题目服务接口。 */
public interface QuestionService {

    List<QuestionContentDTO> getQuestionContent(Question question);

    String toJsonString(Object value);

    Question getQuestionByAppId(long appId);

    QuestionVO getQuestionVOByAppId(long appId, User loginUser);

    Page<Question> listQuestionByPage(long current, long pageSize);

    QuestionVO saveQuestion(Long id, QuestionAddRequest questionRequest, User loginUser);

    QuestionVO generateQuestion(QuestionGenerateRequest questionGenerateRequest, User loginUser) throws Exception;

    Flowable<ModelData> generateQuestionSSE(QuestionGenerateRequest questionGenerateRequest, User loginUser) throws Exception;

    void deleteQuestion(long id, User loginUser);
}
