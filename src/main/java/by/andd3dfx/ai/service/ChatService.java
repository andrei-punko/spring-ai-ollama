package by.andd3dfx.ai.service;

import by.andd3dfx.ai.controller.dto.MsgRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Slf4j
@Service
public class ChatService {

    private final ChatClient chatClient;

    public ChatService(ChatClient.Builder builder) {
        this.chatClient = builder
                // Adjust system message to define role of AI assistant
                .defaultSystem("You are a AI assistant answering questions to user")
                .build();
    }

    public String generate(MsgRequest request) {
        var prompt = request.prompt();
        log.debug("Got prompt ({} chars)", prompt.length());

        return chatClient.prompt()
                .user(prompt)
                .call()
                .content();
    }

    public Flux<String> generateStream(MsgRequest request) {
        var prompt = request.prompt();
        log.debug("Got prompt ({} chars)", prompt.length());

        return chatClient.prompt()
                .user(prompt)
                .stream()
                .content();
    }
}
