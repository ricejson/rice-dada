package com.rice.dada.service.impl;

import static com.rice.dada.exception.BusinessException.require;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rice.dada.exception.BusinessException;
import com.rice.dada.mapper.UserAnswerMapper;
import com.rice.dada.model.dto.question.QuestionContentDTO;
import com.rice.dada.model.dto.question.QuestionOptionDTO;
import com.rice.dada.model.dto.useranswer.UserAnswerAddRequest;
import com.rice.dada.model.entity.App;
import com.rice.dada.model.entity.Question;
import com.rice.dada.model.entity.User;
import com.rice.dada.model.entity.UserAnswer;
import com.rice.dada.scoring_strategy.ScoringStrategyExecutor;
import com.rice.dada.service.*;
import jakarta.annotation.Resource;
import java.util.List;
import org.springframework.stereotype.Service;

/** 用户答题服务。 */
@Service
public class AnswerServiceImpl implements AnswerService {
    @Resource
    private UserAnswerMapper userAnswerMapper;

    @Resource
    private AppService appService;

    @Resource
    private QuestionService questionService;

    @Resource
    private ScoringStrategyExecutor scoringStrategyExecutor;

    @Resource
    private UserService userService;

    @Override
    public UserAnswer addUserAnswer(UserAnswerAddRequest userAnswerAddRequest, User loginUser) {
        Long appId = userAnswerAddRequest.getAppId();
        App app = appService.getAppById(appId, loginUser);
        require(app.getReviewStatus() == 1, 40300, "应用尚未通过审核");
        boolean custom = Integer.valueOf(0).equals(app.getScoringStrategy());
        boolean aiTest = Integer.valueOf(1).equals(app.getAppType())
            && Integer.valueOf(1).equals(app.getScoringStrategy());
        require(custom || aiTest, 50100,
            "当前仅支持自定义评分和 AI 测评评分，暂不支持 AI 得分评分");
        Question question = questionService.getQuestionByAppId(appId);
        require(question != null, 40000, "应用尚未配置题目");
        List<String> choiceList = userAnswerAddRequest.getChoices();
        List<QuestionContentDTO> questionContentList = questionService.getQuestionContent(question);
        require(questionContentList.size() == choiceList.size(), 40000, "请回答全部题目");
        for (int questionIndex = 0; questionIndex < questionContentList.size(); questionIndex++) {
            String choice = choiceList.get(questionIndex);
            boolean validChoice = false;
            for (QuestionOptionDTO questionOption : questionContentList.get(questionIndex).getOptions()) {
                if (questionOption.getKey().equals(choice)) {
                    validChoice = true;
                    break;
                }
            }
            require(validChoice, 40000, "存在无效选项");
        }
        UserAnswer userAnswer;
        try {
            userAnswer = scoringStrategyExecutor.doScore(choiceList, app, loginUser);
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("评分失败", exception);
        }
        require(userAnswer != null, 40000, "当前答案没有匹配的评分结果，请联系应用创建者补充规则");
        userAnswerMapper.insert(userAnswer);
        return userAnswer;
    }

    @Override
    public UserAnswer getUserAnswerById(long id, User loginUser) {
        UserAnswer userAnswer = userAnswerMapper.selectById(id);
        require(userAnswer != null, 40400, "答题记录不存在");
        boolean admin = userService.isAdmin(loginUser);
        boolean owner = userAnswer.getUserId().equals(loginUser.getId());
        require(admin || owner, 40300, "只能查看自己的答题记录");
        return userAnswer;
    }

    @Override
    public Page<UserAnswer> listUserAnswerByPage(long current, long pageSize, Long appId, boolean manage,
            User loginUser) {
        boolean canManage = !manage || userService.isAdmin(loginUser);
        require(canManage, 40300, "仅管理员可操作");
        LambdaQueryWrapper<UserAnswer> queryWrapper = Wrappers.lambdaQuery();
        queryWrapper.eq(!manage, UserAnswer::getUserId, loginUser.getId());
        queryWrapper.eq(appId != null, UserAnswer::getAppId, appId);
        queryWrapper.orderByDesc(UserAnswer::getId);
        Page<UserAnswer> page = new Page<>(current, pageSize);
        Page<UserAnswer> userAnswerPage = userAnswerMapper.selectPage(page, queryWrapper);
        return userAnswerPage;
    }

    @Override
    public void deleteUserAnswer(long id, User loginUser) {
        boolean admin = userService.isAdmin(loginUser);
        require(admin, 40300, "仅管理员可操作");
        getUserAnswerById(id, loginUser);
        userAnswerMapper.deleteById(id);
    }
}
