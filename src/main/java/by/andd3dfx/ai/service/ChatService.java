package by.andd3dfx.ai.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Slf4j
@Service
public class ChatService {

    private final ChatClient chatClient;

    public ChatService(ChatClient.Builder builder, SessionService sessionService) {
        this.chatClient = builder
                // Adjust system message to define role of AI assistant
                .defaultSystem("You are an AI assistant answering questions to user")
                .defaultAdvisors(SessionAdvisors.builder(sessionService).build())
                .build();
    }

    public String generate(String prompt, String conversationId) {
        log.debug("Got prompt ({} chars) for conversation {}", prompt.length(), conversationId);

        return chatClient.prompt()
                .user(prompt)
                .advisors(SessionAdvisors.session(conversationId))
                .call()
                .content();
    }

    public Flux<String> generateStream(String prompt, String conversationId) {
        log.debug("Got prompt ({} chars) for conversation {}", prompt.length(), conversationId);

        return chatClient.prompt()
                .user(prompt)
                .advisors(SessionAdvisors.session(conversationId))
                .stream()
                .content();
    }
}
