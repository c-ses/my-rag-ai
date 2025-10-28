package com.cs.factroy;

import com.cs.factory.ChatModelFactory;
import com.cs.service.ChatService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import reactor.core.publisher.Flux;

@SpringBootTest
public class Tests {

    @Autowired
    private ChatModelFactory chatModelFactory;

    @Test
    public void test() {
        ChatService chatService = chatModelFactory.createChatService(6L, null);
        Flux<String> stringFlux = chatService.chat("你是谁？", "1");

        stringFlux.subscribe(
                System.out::println,           // onNext：输出每个字符串
                Throwable::printStackTrace,    // onError：打印异常
                () -> System.out.println("完成！") // onComplete：结束时回调
        );

        // 因为 Flux 是异步的，测试线程可能提前结束，所以加一个延迟等待
        try {
            Thread.sleep(5000); // 等待输出结束
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

}
