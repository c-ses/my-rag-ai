package com.cs.factory;

import com.cs.entity.LlmConfig;
import com.cs.service.ChatService;
import com.cs.service.LlmConfigService;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

@Component
@RequiredArgsConstructor
public class ChatModelFactory {
    private final LlmConfigService llmConfigService;
    // private final ChatMemory chatMemory;
    private final ContentRetrieverFactory contentRetrieverFactory;
    private final ChatMemoryProvider chatMemoryProvider;



    /**
     * 根据 llmConfigId 动态生成 ChatService 实例
     */
    public ChatService createChatService(Long llmConfigId, @Nullable String ragContextPath) {
        LlmConfig config = llmConfigService.getById(llmConfigId);
        if (config == null) {
            throw new IllegalArgumentException("未找到指定 LlmConfig: " + llmConfigId);
        }

        // 动态生成模型实例
        OpenAiStreamingChatModel model = OpenAiStreamingChatModel.builder()
                .baseUrl(config.getBaseUrl())
                .apiKey(config.getApiKey())
                .modelName(config.getModel())
                .logRequests(true)
                .logResponses(true)
                .build();

        AiServices<ChatService> chatServiceAiServices = AiServices.builder(ChatService.class)
                //.systemMessageProvider() // 提示词
                // .chatModel(model)
                .streamingChatModel(model)
                // .chatMemory(chatMemory);
                .chatMemoryProvider(chatMemoryProvider);

        if (ragContextPath != null)
            chatServiceAiServices.contentRetriever(contentRetrieverFactory.createContentRetriever(Path.of(ragContextPath)));

        // 创建 ChatService 并绑定模型
        return chatServiceAiServices.build();
    }
}
