package ai.ecommerce.backend.account.domain;

import ai.ecommerce.backend.shared.domain.ReadOnlyRepository;
import ai.ecommerce.backend.shared.domain.Status;

import java.util.List;
import java.util.Optional;

public interface SellerRepository extends ReadOnlyRepository<Seller, Long> {

    Optional<Seller> findFirstByUserIdOrderByCreatedAtDesc(Long userId);

    List<Seller> findTop10ByStatusOrderByCreatedAt(Status status);

    long countByStatus(Status status);
}
