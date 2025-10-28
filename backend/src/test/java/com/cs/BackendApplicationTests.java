package com.cs;

import com.cs.service.LlmConfigService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class BackendApplicationTests {

    @Autowired
    private LlmConfigService llmConfigService;
    @Test
    void contextLoads() {
        System.out.println(llmConfigService.list());
    }


}
