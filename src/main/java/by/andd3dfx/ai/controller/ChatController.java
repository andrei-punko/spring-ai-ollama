package by.andd3dfx.ai.controller;

import by.andd3dfx.ai.controller.dto.MsgRequest;
import by.andd3dfx.ai.controller.dto.MsgResponse;
import by.andd3dfx.ai.service.ChatService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.UUID;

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
    public Flux<String> generateStream(@Valid @RequestBody MsgRequest request, HttpServletResponse response) {
        var conversationId = resolveConversationId(request);
        response.setHeader(CONVERSATION_ID_HEADER, conversationId);
        return chatService.generateStream(request.prompt(), conversationId);
    }

    private String resolveConversationId(MsgRequest request) {
        var conversationId = request.conversationId();
        return (conversationId == null || conversationId.isBlank())
                ? UUID.randomUUID().toString()
                : conversationId.trim();
    }
}
