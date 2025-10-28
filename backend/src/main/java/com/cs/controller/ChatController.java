package com.cs.controller;

import com.cs.entity.ChatMemory;
import com.cs.entity.Result;
import com.cs.factory.ChatModelFactory;
import com.cs.service.ChatMemoryService;
import com.cs.service.ChatService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.nio.file.Path;
import java.util.Comparator;
import java.util.Date;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/chat")
@Slf4j
public class ChatController {
    private final ChatModelFactory chatModelFactory;
    private final ChatMemoryService chatMemoryService;
    @Value("${dromara.x-file-storage.local-plus[0].storage-path}")
    private String storagePath;

    @GetMapping("/new")
    public Result newChat() {
        // 新建一个 ChatMemory 对象
        ChatMemory chatMemory = new ChatMemory();
        chatMemory.setUpdatedAt(new Date()); // 可以设置初始时间
        chatMemory.setMessages("[]");
        boolean save = chatMemoryService.save(chatMemory);

        if (save) {
            // 返回新建会话的 ID
            return Result.success(chatMemory.getMemoryId());
        } else {
            return Result.error("创建会话失败");
        }
    }

    /**
     * 会话列表
     * @return
     */
    @GetMapping("/list")
    public Result getMessage() {
        return Result.success(
                chatMemoryService.list().stream()
                        .map(chatMemory -> {
                            chatMemory.setMessages(getFirstMessage(chatMemory.getMessages()));
                            return chatMemory;
                        })
                        .sorted(Comparator.comparing(ChatMemory::getUpdatedAt).reversed())
                        .toList()
        );
    }

    /**
     * 根据ID获取会话内容
     * @param messageId
     * @return
     */
    @GetMapping("/getId")
    public Result getMessageById(@RequestParam("messageId") String messageId) {
        ChatMemory chatMemory = chatMemoryService.getById(messageId);
        if (chatMemory == null) {
            return Result.error("会话不存在");
        }
        return Result.success(chatMemory);
    }


    private String getFirstMessage(String message)  {
        ObjectMapper mapper = new ObjectMapper();

        JsonNode readTree = null;
        try {
            readTree = mapper.readTree(message);
            if (readTree.isEmpty()) {
                return null;
            }
            // 取第一个元素
            JsonNode firstItem = readTree.get(0);

            // 取 contents 数组里的第一个对象
            JsonNode firstContent = firstItem.get("contents").get(0);

            // 取 text 字段
            return firstContent.get("text").asText();
        } catch (JsonProcessingException e) {
            return null;
        }

    }

    @GetMapping
    public Flux<String> chat(@RequestParam("llmConfigId") Long llmConfigId, @RequestParam("message") String message, @RequestParam("messageId") String messageId, @RequestParam(value = "ragContentPath", required = false)String ragContentPath) {
        String path = null;
        if(ragContentPath != null)
            path = Path.of(storagePath, ragContentPath).toString();
        ChatService chatService = chatModelFactory.createChatService(llmConfigId, path);
        return chatService.chat(message, messageId);
    }
}
