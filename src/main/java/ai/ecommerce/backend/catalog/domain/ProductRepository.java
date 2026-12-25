package ai.ecommerce.backend.catalog.domain;

import ai.ecommerce.backend.shared.domain.ReadOnlyRepository;
import ai.ecommerce.backend.shared.domain.Status;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;

import java.util.Collection;
import java.util.List;

public interface ProductRepository extends ReadOnlyRepository<Product, String> {

    List<Product> findByIdInAndProductStatus(Collection<String> ids, Status status);

    Slice<Product> findByProductStatus(Status status, Pageable pageable);

    List<Product> findTop10BySellerIdAndProductStatusAndQuantityLessThanEqualOrderByQuantity(
            Long sellerId, Status status, int quantity);

    long countByProductStatus(Status status);
}
