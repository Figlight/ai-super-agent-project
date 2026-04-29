package com.song.songaiagent.chatmemory;

import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;
import org.objenesis.strategy.StdInstantiatorStrategy;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.util.Assert;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

public class FileBasedChatMemory implements ChatMemory {

    private static final String BASE_DIR =
            System.getProperty("user.dir") + "/tmp/chat-memory";

    private static final ThreadLocal<Kryo> KRYO_THREAD_LOCAL =
            ThreadLocal.withInitial(() -> {
                Kryo kryo = new Kryo();
                kryo.setRegistrationRequired(false);
                kryo.setReferences(true);
                kryo.setInstantiatorStrategy(new StdInstantiatorStrategy());
                return kryo;
            });

    @Override
    public void add(String conversationId, Message message) {
        Assert.hasText(conversationId, "conversationId cannot be null or empty");
        Assert.notNull(message, "message cannot be null");
        this.add(conversationId, List.of(message));
    }

    @Override
    public void add(String conversationId, List<Message> messages) {
        Assert.hasText(conversationId, "conversationId cannot be null or empty");
        Assert.notNull(messages, "messages cannot be null");

        List<Message> messageList = this.get(conversationId);
        messageList.addAll(messages);

        this.saveConversation(conversationId, messageList);
    }

    @Override
    public List<Message> get(String conversationId) {
        Assert.hasText(conversationId, "conversationId cannot be null or empty");

        File file = getConversationFile(conversationId);

        if (!file.exists()) {
            return new ArrayList<>();
        }

        try (Input input = new Input(new FileInputStream(file))) {
            return KRYO_THREAD_LOCAL.get().readObject(input, ArrayList.class);
        } catch (Exception e) {
            throw new RuntimeException("读取聊天记忆失败：" + conversationId, e);
        }
    }

    @Override
    public void clear(String conversationId) {
        Assert.hasText(conversationId, "conversationId cannot be null or empty");

        File file = getConversationFile(conversationId);

        if (file.exists()) {
            file.delete();
        }
    }

    /**
     * 保存聊天记录
     * @param conversationId
     * @param messages
     */
    private void saveConversation(String conversationId, List<Message> messages) {
        File file = getConversationFile(conversationId);

        try {
            file.getParentFile().mkdirs();

            try (Output output = new Output(new FileOutputStream(file))) {
                KRYO_THREAD_LOCAL.get().writeObject(output, new ArrayList<>(messages));
            }
        } catch (Exception e) {
            throw new RuntimeException("保存聊天记忆失败：" + conversationId, e);
        }
    }

    /**
     * 获取聊天记录文件
     * @param conversationId
     * @return
     */
    private File getConversationFile(String conversationId) {
        String safeConversationId = conversationId.replaceAll("[^a-zA-Z0-9_-]", "_");
        return new File(BASE_DIR, safeConversationId + ".kryo");
    }
}