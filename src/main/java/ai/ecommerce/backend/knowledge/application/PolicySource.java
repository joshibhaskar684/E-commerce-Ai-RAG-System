package ai.ecommerce.backend.knowledge.application;

import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/** The store's policies: the markdown files in resources/knowledge. After changing one, rebuild the index. */
@Component
public class PolicySource implements KnowledgeSource {

    static final String POLICY = "policy";
    static final String AUDIENCE = "audience";

    private final Resource[] customerPolicies;
    private final Resource[] sellerPolicies;

    PolicySource(@Value("classpath:knowledge/customer/*.md") Resource[] customerPolicies,
                 @Value("classpath:knowledge/seller/*.md") Resource[] sellerPolicies) {
        this.customerPolicies = customerPolicies;
        this.sellerPolicies = sellerPolicies;
    }

    @Override
    public Stream<List<Document>> batches() {
        return Stream.concat(
                Arrays.stream(customerPolicies).map(file -> sections(file, "customers")),
                Arrays.stream(sellerPolicies).map(file -> sections(file, "sellers")));
    }

    /** One document for each "## section", so a search finds the right paragraph and not a whole page. */
    private static List<Document> sections(Resource file, String audience) {
        String[] parts = read(file).split("(?m)^## ");
        String title = parts[0].lines().findFirst().orElse("").replace("# ", "");
        return Arrays.stream(parts).skip(1)
                .map(section -> Document.builder()
                        .id(audience + "/" + file.getFilename() + "/" + section.lines().findFirst().orElse(""))
                        .text(title + ": " + section.strip())
                        .metadata(TYPE, POLICY)
                        .metadata(AUDIENCE, audience)
                        .build())
                .toList();
    }

    private static String read(Resource file) {
        try {
            return file.getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
