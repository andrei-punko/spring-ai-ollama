package by.andd3dfx.ai.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClient.AdvisorSpec;
import org.springframework.ai.session.SessionService;
import reactor.core.publisher.Flux;

import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    ChatClient.Builder chatClientBuilder;
    @Mock
    ChatClient chatClient;
    @Mock
    ChatClient.ChatClientRequestSpec requestSpec;
    @Mock
    ChatClient.CallResponseSpec responseSpec;
    @Mock
    ChatClient.StreamResponseSpec streamResponseSpec;
    @Mock
    SessionService sessionService;

    ChatService chatService;

    @BeforeEach
    void setUp() {
        when(chatClientBuilder.defaultSystem(anyString())).thenReturn(chatClientBuilder);
        when(chatClientBuilder.defaultAdvisors(anyList())).thenReturn(chatClientBuilder);
        when(chatClientBuilder.build()).thenReturn(chatClient);
        chatService = new ChatService(chatClientBuilder, sessionService);
    }

    @Test
    void generate() {
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user("Tell me about Belarus")).thenReturn(requestSpec);
        when(requestSpec.advisors(ArgumentMatchers.<Consumer<AdvisorSpec>>any())).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(responseSpec);
        when(responseSpec.content()).thenReturn("Some answer");

        var result = chatService.generate("Tell me about Belarus", "conversation-1");

        assertThat(result).isEqualTo("Some answer");
        verify(chatClientBuilder).defaultSystem("You are an AI assistant answering questions to user");
    }

    @Test
    void generateStream() {
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user("Tell me about Belarus")).thenReturn(requestSpec);
        when(requestSpec.advisors(ArgumentMatchers.<Consumer<AdvisorSpec>>any())).thenReturn(requestSpec);
        when(requestSpec.stream()).thenReturn(streamResponseSpec);
        when(streamResponseSpec.content()).thenReturn(Flux.just("First", "Second"));

        var result = chatService.generateStream("Tell me about Belarus", "conversation-1").collectList().block();

        assertThat(result).containsExactly("First", "Second");
    }
}
