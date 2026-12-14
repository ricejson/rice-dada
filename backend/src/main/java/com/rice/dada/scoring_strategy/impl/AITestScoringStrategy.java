package com.rice.dada.scoring_strategy.impl;

import ai.z.openapi.service.model.ChatMessage;
import ai.z.openapi.service.model.ChatMessageRole;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.rice.dada.exception.BusinessException;
import com.rice.dada.manager.AIManager;
import com.rice.dada.model.dto.question.QuestionContentDTO;
import com.rice.dada.model.dto.scoringresult.ScoringResultAIGenerateDTO;
import com.rice.dada.model.entity.*;
import com.rice.dada.scoring_strategy.ScoringStrategy;
import com.rice.dada.scoring_strategy.ScoringStrategyConfig;
import com.rice.dada.service.QuestionService;
import jakarta.annotation.Resource;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * AI 测评类评分策略实现
 * @author ricejson
 */
@ScoringStrategyConfig(appType = 1, scoringStrategy = 1)
@Component
public class AITestScoringStrategy implements ScoringStrategy {

    @Resource
    private QuestionService questionService;

    @Resource
    private AIManager aiManager;

    @Resource
    private RedissonClient redissonClient;

    @Resource
    private ObjectMapper objectMapper;

    /**
     * 本地缓存Map
     */
    private final Cache<String, String> answerCacheMap = Caffeine.newBuilder()
        .initialCapacity(1024)
        .expireAfterAccess(2L, TimeUnit.HOURS)
        .build();

    private final String AI_ANSWER_LOCK = "AI_ANSWER_LOCK";

    private static final String SYSTEM_PROMPT = """
        你是个严谨的判题专家，我会给你提供如下输入信息：
        ```
        应用名称
        【【【应用描述】】】
        题目和用户答案构成的列表，格式为[{"title": "题目内容", "answer": "用户回答"}]
        ```

        请你根据上述信息，严格按照以下步骤来进行评价
        1. 要求：需要给出明确的评价结果，评价名称（尽量简短），评价描述（尽量详细，大于200字）
        2. 严格按照以下 JSON 结构输出评价名称和评价描述
        ```
        {"resultName": "评价名称", "resultDesc": "评价描述"}
        ```
        resultName 是评价名称，resultDesc 是评价描述
        3. 返回格式必须为 JSON 对象，不要包含多余的内容
        """;

    @Override
    public UserAnswer doScore(List<String> answers, App app, User loginUser) throws Exception {
        // 0. 是否命中缓存
        String cachedKey = buildCacheKey(app, answers);
        String userAnswerStr = answerCacheMap.getIfPresent(cachedKey);
        if (!StringUtils.hasText(userAnswerStr)) {
            // 分布式锁
            RLock lock = null;
            try {
                lock = redissonClient.getLock(AI_ANSWER_LOCK + cachedKey);
                // 等待3秒，15秒自动释放
                boolean res = lock.tryLock(3, 15, TimeUnit.SECONDS);
                if (res) {
                    // 1. 获取题目列表
                    Question question = questionService.getQuestionByAppId(app.getId());
                    List<QuestionContentDTO> questionContents = questionService.getQuestionContent(question);
                    // 2. 调用 AI 获取评分结果
                    ChatMessage systemMessage = ChatMessage.builder()
                        .role(ChatMessageRole.SYSTEM.value())
                        .content(SYSTEM_PROMPT)
                        .build();
                    ChatMessage userMessage = ChatMessage.builder()
                        .role(ChatMessageRole.USER.value())
                        .content(buildUserPrompt(app, answers, questionContents))
                        .build();
                    userAnswerStr = aiManager.call(List.of(systemMessage, userMessage));
                    // 额外存储到缓存中
                    answerCacheMap.put(cachedKey, userAnswerStr);
                } else {
                    throw new BusinessException(50000, "竞争分布式锁失败!");
                }
            } finally {
                // 务必要释放锁
                if (lock != null && lock.isLocked() && lock.isHeldByCurrentThread()) {
                    lock.unlock();
                }
            }
        }
        // 3. 生成用户答案记录
        UserAnswer userAnswer = objectMapper.readValue(userAnswerStr, UserAnswer.class);
        userAnswer.setAppId(app.getId());
        userAnswer.setAppType(app.getAppType());
        userAnswer.setScoringStrategy(app.getScoringStrategy());
        String choicesJson = objectMapper.writeValueAsString(answers);
        userAnswer.setChoices(choicesJson);
        userAnswer.setUserId(loginUser.getId());
        return userAnswer;
    }

    private String buildUserPrompt(App app, List<String> answers, List<QuestionContentDTO> questionContents) throws JsonProcessingException {
        StringBuilder builder = new StringBuilder();
        // 拼接应用名称
        builder.append(app.getAppName()).append("\n");
        // 拼接应用描述
        builder.append(app.getAppDesc()).append("\n");
        // 拼接题目和答案
        List<ScoringResultAIGenerateDTO> questionAnswerPairs = new ArrayList<>(answers.size());
        for (int i = 0; i < answers.size(); i++) {
            ScoringResultAIGenerateDTO questionAnswerPair = new ScoringResultAIGenerateDTO();
            QuestionContentDTO questionContentDTO = questionContents.get(i);
            questionAnswerPair.setTitle(questionContentDTO.getTitle());
            for (int j = 0; j < questionContentDTO.getOptions().size(); j++) {
                if (questionContentDTO.getOptions().get(j).getKey().equals(answers.get(i))) {
                    questionAnswerPair.setAnswer(questionContentDTO.getOptions().get(j).getValue());
                    break;
                }
            }
            questionAnswerPairs.add(questionAnswerPair);
        }
        String questionAnswerPairsStr = objectMapper.writeValueAsString(questionAnswerPairs);
        builder.append(questionAnswerPairsStr);
        return builder.toString();
    }

    /**
     * 构建本地缓存key，格式为appid:answers
     * @return 缓存key
     */
    private String buildCacheKey(App app, List<String> answers) throws JsonProcessingException {
        // answers 压缩
        String answersJsonStr = objectMapper.writeValueAsString(answers);
        String digestAnswerStr = DigestUtils.md5DigestAsHex(answersJsonStr.getBytes(StandardCharsets.UTF_8));
        return String.format("%s:%s", app.getId(), digestAnswerStr);
    }

}
