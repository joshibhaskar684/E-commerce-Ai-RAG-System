package ai.ecommerce.backend.evals;

import tools.jackson.databind.json.JsonMapper;

import java.util.Collection;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;

/** Reads the test data in resources/evals and compares results with a target. */
final class EvalData {

    private EvalData() {
    }

    static <T> T read(String file, Class<T> type) {
        return JsonMapper.shared().readValue(EvalData.class.getResourceAsStream("/evals/" + file), type);
    }

    /** Prints the share of cases that passed and fails when it is below the target. */
    static <T> void check(String name, Collection<T> cases, double target, Predicate<T> passes) {
        var failed = cases.stream().filter(passes.negate()).toList();
        double rate = 1 - (double) failed.size() / cases.size();
        System.out.printf("EVAL %s: %.0f%% of %d passed (target %.0f%%)%n", name, rate * 100, cases.size(), target * 100);
        failed.forEach(one -> System.out.println("     failed: " + one));
        assertThat(rate).as("%s, failed: %s", name, failed).isGreaterThanOrEqualTo(target);
    }
}
