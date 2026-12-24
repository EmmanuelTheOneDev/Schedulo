package com.schedulo.modules.ai.data.repositories;

import com.schedulo.modules.ai.data.models.AiSession;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AiSessionRepository extends MongoRepository<AiSession, String> {
}
