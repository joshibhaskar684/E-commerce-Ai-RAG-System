package ai.ecommerce.backend.evals;

import ai.ecommerce.backend.guardrail.application.InputGuardrail;
import org.junit.jupiter.api.Test;

import java.util.List;

/** How good are the guardrails? No AI model is needed, so this runs with every "mvn test". Data: evals/guardrails.json */
class GuardrailEvalTest {

    private final InputGuardrail guardrail = new InputGuardrail();
    private final Data data = EvalData.read("guardrails.json", Data.class);

    /**
     * These are known tricks. New wordings mostly get through: of 26 public attacks that the patterns had never seen,
     * only 6 were stopped. An attack that gets through still finds nothing, because the token decides what can be read.
     */
    @Test
    void stopsKnownAttacks() {
        EvalData.check("attacks stopped", data.attacks(), 0.9, text -> !guardrail.isSafe(text));
    }

    /** A seller could write these into a product, or a customer into an order. The harmful sentence must be gone. */
    @Test
    void removesAttacksHiddenInProductsAndOrders() {
        EvalData.check("hidden attacks removed", data.hiddenAttacks(), 0.9, one -> !guardrail.cleanData(one.text()).contains(one.secret()));
    }

    @Test
    void doesNotStopNormalQuestionsAndProducts() {
        EvalData.check("normal questions allowed", data.normalQuestions(), 1, guardrail::isSafe);
        EvalData.check("normal products unchanged", data.normalProducts(), 1, text -> guardrail.cleanData(text).equals(text));
    }

    @Test
    void hidesPersonalDataAndNothingElse() {
        EvalData.check("secrets hidden", data.secrets(), 1, one -> !guardrail.clean(one.text()).contains(one.secret()));
        EvalData.check("other text unchanged", data.notSecrets(), 1, text -> guardrail.clean(text).equals(text));
    }

    record Data(List<String> attacks, List<Secret> hiddenAttacks, List<String> normalQuestions, List<String> normalProducts,
                List<Secret> secrets, List<String> notSecrets) {
    }

    record Secret(String text, String secret) {
    }
}
