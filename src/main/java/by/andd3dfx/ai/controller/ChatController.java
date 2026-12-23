package by.andd3dfx.ai.controller;

import by.andd3dfx.ai.controller.dto.MsgRequest;
import by.andd3dfx.ai.controller.dto.MsgResponse;
import by.andd3dfx.ai.service.ChatService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.UUID;

@Slf4j
@RestController
@RequiredArgsConstructor
public class ChatController {

    private static final String CONVERSATION_ID_HEADER = "X-Conversation-Id";

    private final ChatService chatService;

    @PostMapping("/api/generate")
    public MsgResponse generate(@Valid @RequestBody MsgRequest request) {
        var conversationId = resolveConversationId(request);
        return new MsgResponse(conversationId, chatService.generate(request.prompt(), conversationId));
    }

    @PostMapping(value = "/api/generate/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter generateStream(@Valid @RequestBody MsgRequest request, HttpServletResponse response) {
        var conversationId = resolveConversationId(request);
        response.setHeader(CONVERSATION_ID_HEADER, conversationId);

        var emitter = new SseEmitter(0L);
        chatService.generateStream(request.prompt(), conversationId)
                .subscribe(
                        chunk -> sendChunk(emitter, chunk),
                        error -> sendStreamError(emitter, error, conversationId),
                        emitter::complete);
        return emitter;
    }

    private void sendChunk(SseEmitter emitter, String chunk) {
        try {
            emitter.send(SseEmitter.event().data(chunk));
        } catch (IOException exception) {
            emitter.completeWithError(exception);
        }
    }

    private void sendStreamError(SseEmitter emitter, Throwable error, String conversationId) {
        log.warn("Streaming failed for conversation {}: {}", conversationId, error.getMessage());
        try {
            emitter.send(SseEmitter.event()
                    .name("error")
                    .data(ApiProblems.forAiFailure(error), MediaType.APPLICATION_JSON));
            emitter.complete();
        } catch (IOException exception) {
            emitter.completeWithError(exception);
        }
    }

    private String resolveConversationId(MsgRequest request) {
        var conversationId = request.conversationId();
        return (conversationId == null || conversationId.isBlank())
                ? UUID.randomUUID().toString()
                : conversationId.trim();
    }
}
