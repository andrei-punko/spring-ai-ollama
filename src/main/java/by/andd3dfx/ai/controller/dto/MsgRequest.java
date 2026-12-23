package by.andd3dfx.ai.controller.dto;

import jakarta.validation.constraints.NotBlank;

public record MsgRequest(
        @NotBlank(message = "prompt must not be blank") String prompt,
        String conversationId) {
}
