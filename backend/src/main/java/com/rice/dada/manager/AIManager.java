package com.rice.dada.manager;

import ai.z.openapi.ZhipuAiClient;
import ai.z.openapi.service.model.ChatCompletionCreateParams;
import ai.z.openapi.service.model.ChatMessage;
import ai.z.openapi.service.model.ChatMessageRole;
import ai.z.openapi.service.model.ModelData;
import io.reactivex.rxjava3.core.Flowable;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * AI 通用能力下沉
 * @author ricejson
 */
@Component
public class AIManager {

    public static final float DEFAULT_TEMPERATURE = 0.6f;

    @Resource
    private ZhipuAiClient zhipuAiClient;

    public String call(List<ChatMessage> messageList) {
        return call(messageList, DEFAULT_TEMPERATURE);
    }

    public Object call(String userMessage) {
        return call(
            List.of(ChatMessage.builder()
                    .role(ChatMessageRole.USER.value())
                    .content(userMessage)
                    .build()
            ),
            DEFAULT_TEMPERATURE
        );
    }

    public String call(List<ChatMessage> messageList, float temperature) {
        ChatCompletionCreateParams completionCreateParams = ChatCompletionCreateParams.builder()
            .model("glm-5.4")
            .stream(Boolean.FALSE)
            .temperature(temperature)
            .messages(messageList)
            .build();
        return (String) zhipuAiClient.chat()
            .createChatCompletion(completionCreateParams)
            .getData()
            .getChoices()
            .get(0)
            .getMessage()
            .getContent();
    }

    public Flowable<ModelData> stream(List<ChatMessage> messageList) {
        return stream(messageList, DEFAULT_TEMPERATURE);
    }

    public Flowable<ModelData> stream(String userMessage) {
        return stream(
            List.of(ChatMessage.builder()
                .role(ChatMessageRole.USER.value())
                .content(userMessage)
                .build()
            ),
            DEFAULT_TEMPERATURE
        );
    }

    public Flowable<ModelData> stream(List<ChatMessage> messageList, float temperature) {
        ChatCompletionCreateParams completionCreateParams = ChatCompletionCreateParams.builder()
            .model("glm-5.4")
            .stream(Boolean.TRUE)
            .temperature(temperature)
            .messages(messageList)
            .build();
        return zhipuAiClient.chat()
            .createChatCompletion(completionCreateParams)
            .getFlowable();
    }

}
