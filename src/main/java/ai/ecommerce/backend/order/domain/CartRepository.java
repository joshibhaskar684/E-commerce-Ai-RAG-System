package ai.ecommerce.backend.order.domain;

import ai.ecommerce.backend.shared.domain.ReadOnlyRepository;

import java.util.Optional;

public interface CartRepository extends ReadOnlyRepository<Cart, String> {

    Optional<Cart> findFirstByUserId(Long userId);
}
