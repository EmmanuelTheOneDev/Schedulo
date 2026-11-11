package com.schedulo.modules.auth.data.repositories;

import com.schedulo.modules.auth.data.models.User;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface UserRepository extends MongoRepository<User, String> {
}
