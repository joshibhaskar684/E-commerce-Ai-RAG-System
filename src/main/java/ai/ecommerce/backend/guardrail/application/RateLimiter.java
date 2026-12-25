package ai.ecommerce.backend.guardrail.application;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/** Limits how many questions one user, or one guest's IP address, can ask in a minute. Every answer costs money or time. */
@Component
public class RateLimiter {

    private final int limit;
    private final Map<String, Integer> questions = new HashMap<>();
    private long currentMinute;

    public RateLimiter(@Value("${assistant.questions-per-minute}") int limit) {
        this.limit = limit;
    }

    public boolean allows(String who) {
        return allows(who, System.currentTimeMillis() / 60_000);
    }

    synchronized boolean allows(String who, long minute) {
        if (minute != currentMinute) {
            questions.clear();
            currentMinute = minute;
        }
        return questions.merge(who, 1, Integer::sum) <= limit;
    }
}
