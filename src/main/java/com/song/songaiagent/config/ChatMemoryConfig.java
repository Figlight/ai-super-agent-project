package com.song.songaiagent.config;



import com.song.songaiagent.chatmemory.FileBasedChatMemory;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatMemoryConfig {

    /**
     * 自定义ChatMemory 将消息存储到文件中 而不是内存中
     * @return
     */
    @Bean
    public ChatMemory chatMemory() {
        return new FileBasedChatMemory();
    }
}
