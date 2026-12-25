package ai.ecommerce.backend.catalog.application;

import java.math.BigDecimal;

/** What a seller is told about a product that is running out. */
public record StockView(String product, Integer unitsLeft, BigDecimal price) {
}
