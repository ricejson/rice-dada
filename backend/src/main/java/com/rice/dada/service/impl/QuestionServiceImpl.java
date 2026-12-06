package com.rice.dada.service.impl;

import static com.rice.dada.exception.BusinessException.require;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rice.dada.mapper.QuestionMapper;
import com.rice.dada.model.dto.question.QuestionAddRequest;
import com.rice.dada.model.dto.question.QuestionContentDTO;
import com.rice.dada.model.dto.question.QuestionOptionDTO;
import com.rice.dada.model.entity.App;
import com.rice.dada.model.entity.Question;
import com.rice.dada.model.entity.User;
import com.rice.dada.model.vo.QuestionVO;
import com.rice.dada.service.*;
import jakarta.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

/** 题目服务。 */
@Service
public class QuestionServiceImpl implements QuestionService {
    @Resource
    private QuestionMapper questionMapper;

    @Resource
    private AppService appService;

    @Resource
    private ObjectMapper objectMapper;

    @Override
    public List<QuestionContentDTO> getQuestionContent(Question question) {
        try {
            String questionContentJson = question.getQuestionContent();
            TypeReference<List<QuestionContentDTO>> typeReference = new TypeReference<>() {
            };
            List<QuestionContentDTO> questionContentList = objectMapper.readValue(questionContentJson, typeReference);
            return questionContentList;
        } catch (Exception exception) {
            throw new IllegalStateException("题目数据格式异常", exception);
        }
    }

    @Override
    public String toJsonString(Object value) {
        try {
            String json = objectMapper.writeValueAsString(value);
            return json;
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    @Override
    public Question getQuestionByAppId(long appId) {
        LambdaQueryWrapper<Question> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(Question::getAppId, appId);
        Question question = questionMapper.selectOne(queryWrapper);
        return question;
    }

    @Override
    public QuestionVO getQuestionVOByAppId(long appId, User loginUser) {
        App app = appService.getAppById(appId, loginUser);
        Question question = getQuestionByAppId(appId);
        if (question == null) {
            return null;
        }
        List<QuestionContentDTO> questionContentList = getQuestionContent(question);
        boolean canEdit = appService.canEditApp(app, loginUser);
        if (!canEdit) {
            // 公开题目仅展示标题与选项内容，不暴露评分信息。
            for (QuestionContentDTO questionContent : questionContentList) {
                for (QuestionOptionDTO questionOption : questionContent.getOptions()) {
                    questionOption.setScore(null);
                    questionOption.setProp(null);
                }
            }
        }
        QuestionVO questionVO = new QuestionVO();
        questionVO.setId(question.getId());
        questionVO.setAppId(appId);
        questionVO.setUserId(question.getUserId());
        questionVO.setQuestionContent(questionContentList);
        return questionVO;
    }

    @Override
    public Page<Question> listQuestionByPage(long current, long pageSize) {
        LambdaQueryWrapper<Question> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.orderByDesc(Question::getId);
        Page<Question> page = new Page<>(current, pageSize);
        Page<Question> questionPage = questionMapper.selectPage(page, queryWrapper);
        return questionPage;
    }

    @Override
    public QuestionVO saveQuestion(Long id, QuestionAddRequest questionRequest, User loginUser) {
        Long appId = questionRequest.getAppId();

        App app = appService.getEditableApp(appId, loginUser);
        List<QuestionContentDTO> questionContentList = questionRequest.getQuestionContent();
        for (QuestionContentDTO questionContent : questionContentList) {
            Set<String> optionKeySet = new HashSet<>();
            for (QuestionOptionDTO questionOption : questionContent.getOptions()) {
                boolean uniqueOptionKey = optionKeySet.add(questionOption.getKey());
                require(uniqueOptionKey, 40000, "同一道题的选项 key 不能重复");
                if (app.getAppType() == 0) {
                    require(questionOption.getScore() != null, 40000, "得分题的每个选项必须设置分数");
                } else {
                    String prop = questionOption.getProp();
                    require(prop != null && !prop.isBlank(), 40000, "测评题的每个选项必须设置属性");
                }
            }
        }

        Question question;
        if (id == null) {
            Question existingQuestion = getQuestionByAppId(appId);
            require(existingQuestion == null, 40900, "该应用已有题目，请编辑现有题目");
            question = new Question();
            question.setAppId(appId);
            question.setUserId(loginUser.getId());
        } else {
            question = questionMapper.selectById(id);
            require(question != null, 40400, "题目不存在");
            require(question.getAppId().equals(appId), 40000, "不能移动题目到其他应用");
        }
        String questionContentJson = toJsonString(questionContentList);
        int contentByteLength = questionContentJson.getBytes(StandardCharsets.UTF_8).length;
        require(contentByteLength <= 65535, 40000, "题目内容过大，请精简题目或选项");
        question.setQuestionContent(questionContentJson);
        if (id == null) {
            questionMapper.insert(question);
        } else {
            questionMapper.updateById(question);
        }
        appService.resetAppReview(appId);
        QuestionVO questionVO = getQuestionVOByAppId(appId, loginUser);
        return questionVO;
    }

    @Override
    public void deleteQuestion(long id, User loginUser) {
        Question question = questionMapper.selectById(id);
        require(question != null, 40400, "题目不存在");
        Long appId = question.getAppId();

        appService.getEditableApp(appId, loginUser);
        questionMapper.deleteById(id);
        appService.resetAppReview(appId);
    }
}
