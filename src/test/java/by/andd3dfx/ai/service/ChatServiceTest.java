package by.andd3dfx.ai.service;

import by.andd3dfx.ai.controller.dto.MsgRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import reactor.core.publisher.Flux;

import static org.assertj.core.api.Assertions.assertThat;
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

    ChatService chatService;

    @BeforeEach
    void setUp() {
        when(chatClientBuilder.defaultSystem(anyString())).thenReturn(chatClientBuilder);
        when(chatClientBuilder.build()).thenReturn(chatClient);
        chatService = new ChatService(chatClientBuilder);
    }

    @Test
    void generate() {
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user("Tell me about Belarus")).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(responseSpec);
        when(responseSpec.content()).thenReturn("Some answer");

        var result = chatService.generate(new MsgRequest("Tell me about Belarus"));

        assertThat(result).isEqualTo("Some answer");
        verify(chatClientBuilder).defaultSystem(anyString());
    }

    @Test
    void generateStream() {
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user("Tell me about Belarus")).thenReturn(requestSpec);
        when(requestSpec.stream()).thenReturn(streamResponseSpec);
        when(streamResponseSpec.content()).thenReturn(Flux.just("First", "Second"));

        var result = chatService.generateStream(new MsgRequest("Tell me about Belarus")).collectList().block();

        assertThat(result).containsExactly("First", "Second");
    }
}
