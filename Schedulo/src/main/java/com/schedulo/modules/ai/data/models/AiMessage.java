package com.schedulo.modules.ai.data.models;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** One turn in the intake conversation; role is "system", "assistant" or "user". */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiMessage {
    private String role;
    private String content;
}
