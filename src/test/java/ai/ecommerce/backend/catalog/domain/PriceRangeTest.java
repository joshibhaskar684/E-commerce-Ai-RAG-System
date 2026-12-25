package ai.ecommerce.backend.catalog.domain;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class PriceRangeTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Best phones under ₹20,000             |       | 20000
            phones between 10k and 15k            | 10000 | 15000
            phones from Rs. 15000 to Rs. 10000    | 10000 | 15000
            laptop above 50000                    | 50000 |
            shoes below rs 999                    |       | 999
            mobile 15 hazar ke andar              |       | 15000
            1.5 lakh tak ka laptop                |       | 150000
            something under ₹40                   |       | 40
            phone with more than 8 GB RAM         |       |
            phone with more than 128 GB storage   |       |
            can you deliver within 5 days         |       |
            rated above 4                         |       |
            red saree                             |       |
            """)
    void readsTheBudgetFromTheQuestion(String question, BigDecimal min, BigDecimal max) {
        assertThat(PriceRange.in(question)).usingRecursiveComparison()
                .withComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                .isEqualTo(new PriceRange(min, max));
    }
}
