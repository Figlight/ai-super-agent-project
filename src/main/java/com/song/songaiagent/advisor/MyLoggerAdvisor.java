package com.song.songaiagent.advisor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisor;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisorChain;
import reactor.core.publisher.Flux;

@Slf4j
public class MyLoggerAdvisor implements CallAdvisor, StreamAdvisor {

    @Override
    public String getName() {
        return this.getClass().getSimpleName();
    }

    @Override
    public int getOrder() {
        return 0;
    }

    private ChatClientRequest before(ChatClientRequest request) {
        log.info("AI Request: {}", request.prompt().getUserMessage().getText());
        return request;
    }

    private void observeAfter(ChatClientResponse response) {
        if (response.chatResponse() != null
                && response.chatResponse().getResult() != null
                && response.chatResponse().getResult().getOutput() != null) {
            log.info("AI Response: {}", response.chatResponse().getResult().getOutput().getText());
        }
    }

    /**
     * 拦截调用请求
     * @param request
     * @param chain
     * @return
     */
    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        request = this.before(request);

        ChatClientResponse response = chain.nextCall(request);

        this.observeAfter(response);
        return response;
    }

    /*@Override
    public Flux<ChatClientResponse> adviseStream(ChatClientRequest request, StreamAdvisorChain chain) {
        request = this.before(request);
        Flux<ChatClientResponse> responses = chain.nextStream(request);

        return new ChatClientMessageAggregator()
                .aggregateChatClientResponse(responses, this::observeAfter);
    }*/

    /**
     * 拦截流式请求
     * @param request
     * @param chain
     * @return
     */
    @Override
    public Flux<ChatClientResponse> adviseStream(
            ChatClientRequest request,
            StreamAdvisorChain chain
    ) {
        request = this.before(request);
        StringBuilder content = new StringBuilder();

        return chain.nextStream(request)
                .doOnNext(response -> {
                    if (response.chatResponse() != null
                            && response.chatResponse().getResult() != null
                            && response.chatResponse().getResult().getOutput() != null) {

                        String text = response.chatResponse()
                                .getResult()
                                .getOutput()
                                .getText();

                        if (text != null) {
                            content.append(text);
                        }
                    }
                })
                .doOnComplete(() -> log.info("AI Response: {}", content));
    }

}