package ai.ecommerce.backend.account.domain;

import ai.ecommerce.backend.shared.domain.ReadOnlyRepository;
import ai.ecommerce.backend.shared.domain.Status;

import java.util.List;

public interface ShopRepository extends ReadOnlyRepository<Shop, Long> {

    List<Shop> findBySellerId(Long sellerId);

    List<Shop> findTop10ByStatusOrderByCreatedAt(Status status);

    long countByStatus(Status status);
}
