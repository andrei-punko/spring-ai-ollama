package by.andd3dfx.ai.controller.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MsgRequest {

    @NotBlank(message = "prompt must not be blank")
    private String prompt;
}
