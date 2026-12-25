package ai.ecommerce.backend.order.infrastructure;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.convert.MongoConverter;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

/** Orders, payments, refunds and carts live in the Cart Service database (spring.mongodb.uri). */
@Configuration
@EnableMongoRepositories(basePackages = "ai.ecommerce.backend.order", mongoTemplateRef = "mongoTemplate")
public class OrderMongoConfig {

    @Bean
    MongoTemplate mongoTemplate(MongoDatabaseFactory factory, MongoConverter converter) {
        return new MongoTemplate(factory, converter);
    }
}
