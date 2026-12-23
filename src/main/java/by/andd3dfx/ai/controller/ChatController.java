package by.andd3dfx.ai.controller;

import by.andd3dfx.ai.controller.dto.MsgRequest;
import by.andd3dfx.ai.controller.dto.MsgResponse;
import by.andd3dfx.ai.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping("/api/generate")
    public MsgResponse generate(@Valid @RequestBody MsgRequest request) {
        return new MsgResponse(chatService.generate(request));
    }

    @PostMapping(value = "/api/generate/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> generateStream(@Valid @RequestBody MsgRequest request) {
        return chatService.generateStream(request);
    }
}
