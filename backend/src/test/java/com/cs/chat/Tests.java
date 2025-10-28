package com.cs.chat;

import com.cs.controller.ChatController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class Tests {

    @Autowired
    private ChatController chatController;

    @Test
    public void test() {
        System.out.println(chatController.getMessage());
    }
}
