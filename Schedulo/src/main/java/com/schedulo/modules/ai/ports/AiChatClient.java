package com.schedulo.modules.ai.ports;

import com.schedulo.modules.ai.data.models.AiMessage;

import java.util.List;

/** Port for the language model so the intake service does not depend on an HTTP provider. */
public interface AiChatClient {
    String chat(String sessionId, List<AiMessage> messages);
}
