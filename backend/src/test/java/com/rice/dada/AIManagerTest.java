package com.rice.dada;

import com.rice.dada.manager.AIManager;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class AIManagerTest {

    @Resource
    private AIManager aiManager;

    @Test
    public void testCall() {
        System.out.println(aiManager.call("你是谁？"));
    }
}
