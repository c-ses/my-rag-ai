package com.cs.repository;

import com.cs.entity.ChatMemory;
import com.cs.service.ChatMemoryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageDeserializer;
import dev.langchain4j.data.message.ChatMessageSerializer;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class pgChatMemoryStore implements ChatMemoryStore {

    private final ChatMemoryService chatMemoryService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
        if (memoryId == null) return List.of();

        ChatMemory entity = chatMemoryService.getById(memoryId.toString());
        if (entity == null || entity.getMessages() == null) return List.of();

        try {
            // messages 是 JSON 字符串，反序列化为 List<ChatMessage>
            return ChatMessageDeserializer.messagesFromJson(entity.getMessages());
        } catch (Exception e) {
            e.printStackTrace();
            return List.of();
        }
    }

    @Override
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        if (memoryId == null || messages == null) return;

        try {
            String json = ChatMessageSerializer.messagesToJson(messages);

            ChatMemory entity = new ChatMemory();
            entity.setMemoryId(memoryId.toString());
            entity.setMessages(json);
            entity.setUpdatedAt(new Date());

            // 插入或更新
            chatMemoryService.saveOrUpdate(entity);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void deleteMessages(Object memoryId) {
        if (memoryId == null) return;

        chatMemoryService.removeById(memoryId.toString());
    }
}
