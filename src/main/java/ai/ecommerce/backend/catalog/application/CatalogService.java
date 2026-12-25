package ai.ecommerce.backend.catalog.application;

import ai.ecommerce.backend.catalog.domain.PriceRange;
import ai.ecommerce.backend.catalog.domain.Product;
import ai.ecommerce.backend.catalog.domain.ProductRepository;
import ai.ecommerce.backend.shared.domain.CurrentUser;
import ai.ecommerce.backend.shared.domain.Status;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CatalogService {

    private static final int LOW_STOCK = 5;

    private final ProductRepository products;

    /** Current price and stock of these products, best match first. Products no longer on sale are left out. */
    public List<Product> findOnSale(List<String> idsByRelevance, PriceRange budget, int limit) {
        return products.findByIdInAndProductStatus(idsByRelevance, Status.ACTIVE).stream()
                .filter(product -> budget.contains(product.price()))
                .sorted(Comparator.comparingInt(product -> idsByRelevance.indexOf(product.id())))
                .limit(limit)
                .toList();
    }

    public Slice<Product> onSale(Pageable page) {
        return products.findByProductStatus(Status.ACTIVE, page);
    }

    public List<StockView> lowStock(CurrentUser user) {
        return products.findTop10BySellerIdAndProductStatusAndQuantityLessThanEqualOrderByQuantity(
                        user.requireSellerId(), Status.ACTIVE, LOW_STOCK).stream()
                .map(product -> new StockView(product.name(), product.quantity(), product.price()))
                .toList();
    }

    public long countOnSale(CurrentUser user) {
        user.requireAdmin();
        return products.countByProductStatus(Status.ACTIVE);
    }
}
