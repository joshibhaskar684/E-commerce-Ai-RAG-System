package ai.ecommerce.backend.catalog.infrastructure;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.SimpleMongoClientDatabaseFactory;
import org.springframework.data.mongodb.core.convert.MongoConverter;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

/** Products live in the Product Service database, which can be different from the one that holds orders. */
@Configuration
@EnableMongoRepositories(basePackages = "ai.ecommerce.backend.catalog", mongoTemplateRef = "catalogMongoTemplate")
public class CatalogMongoConfig {

    @Bean
    MongoTemplate catalogMongoTemplate(@Value("${catalog.mongodb.uri}") String uri, MongoConverter converter) {
        return new MongoTemplate(new SimpleMongoClientDatabaseFactory(uri), converter);
    }
}
