package com.schedulo.modules.provider.data.repository;

import com.schedulo.modules.provider.data.models.Provider;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface ProviderRepository extends MongoRepository<Provider, String> {

    Optional<Provider> findBySlug(String slug);

    Optional<Provider> findByUserId(String userId);

    boolean existsBySlug(String slug);

    boolean existsByUserId(String userId);
}
