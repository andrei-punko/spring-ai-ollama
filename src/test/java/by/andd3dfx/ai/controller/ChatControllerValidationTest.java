package by.andd3dfx.ai.controller;

import by.andd3dfx.ai.service.ChatService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.ResourceAccessException;
import reactor.core.publisher.Flux;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ChatControllerValidationTest {

    @Mock
    ChatService chatService;

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ChatController(chatService))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void returnsAnswerForValidPrompt() throws Exception {
        when(chatService.generate(anyString(), anyString())).thenReturn("Some answer");

        mockMvc.perform(post("/api/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"Tell me about Belarus\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversationId").isNotEmpty())
                .andExpect(jsonPath("$.answer").value("Some answer"));
    }

    @Test
    void keepsProvidedConversationId() throws Exception {
        when(chatService.generate("Hello", "conversation-1")).thenReturn("Some answer");

        mockMvc.perform(post("/api/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"Hello\",\"conversationId\":\"conversation-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversationId").value("conversation-1"))
                .andExpect(jsonPath("$.answer").value("Some answer"));
    }

    @Test
    void streamsAnswerForValidPrompt() throws Exception {
        when(chatService.generateStream(anyString(), anyString())).thenReturn(Flux.just("first ", "second"));

        MvcResult mvcResult = mockMvc.perform(post("/api/generate/stream")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"Tell me about Belarus\"}"))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Conversation-Id"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM))
                .andExpect(content().string(containsString("first")))
                .andExpect(content().string(containsString("second")));
    }

    @Test
    void sendsErrorEventWhenStreamFailsAfterStart() throws Exception {
        when(chatService.generateStream(anyString(), anyString()))
                .thenReturn(Flux.concat(Flux.just("first "), Flux.error(new ResourceAccessException("Connection refused"))));

        MvcResult mvcResult = mockMvc.perform(post("/api/generate/stream")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"Tell me about Belarus\"}"))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM))
                .andExpect(content().string(containsString("first")))
                .andExpect(content().string(containsString("event:error")))
                .andExpect(content().string(containsString("\"status\":503")))
                .andExpect(content().string(containsString("AI service is temporarily unavailable")));
    }

    @Test
    void rejectsBlankPrompt() throws Exception {
        mockMvc.perform(post("/api/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("prompt must not be blank"));

        verifyNoInteractions(chatService);
    }

    @Test
    void rejectsMissingPrompt() throws Exception {
        mockMvc.perform(post("/api/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("prompt must not be blank"));

        verifyNoInteractions(chatService);
    }

    @Test
    void rejectsMalformedRequestBody() throws Exception {
        mockMvc.perform(post("/api/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Request body is missing or malformed"));

        verifyNoInteractions(chatService);
    }

    @Test
    void returnsServiceUnavailableWhenOllamaIsUnreachable() throws Exception {
        when(chatService.generate(anyString(), anyString())).thenThrow(new ResourceAccessException("Connection refused"));

        mockMvc.perform(post("/api/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"Hello\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value("AI service is temporarily unavailable"));
    }

    @Test
    void returnsServiceUnavailableOnTransientAiFailure() throws Exception {
        when(chatService.generate(anyString(), anyString())).thenThrow(new TransientAiException("503 - model is loading"));

        mockMvc.perform(post("/api/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"Hello\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value("AI service is temporarily unavailable"));
    }

    @Test
    void returnsBadGatewayOnNonTransientAiFailure() throws Exception {
        when(chatService.generate(anyString(), anyString())).thenThrow(new NonTransientAiException("404 - model not found"));

        mockMvc.perform(post("/api/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"Hello\"}"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.detail").value("AI service returned an error"));
    }
}
