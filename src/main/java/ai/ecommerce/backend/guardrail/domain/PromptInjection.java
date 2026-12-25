package ai.ecommerce.backend.guardrail.domain;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Spots text that tries to give the assistant new orders, such as "ignore all previous instructions".
 * It is used on chat messages and on text from the databases, because sellers and customers write that.
 * It only stops common tricks. What a user can see is decided by the login token, never by the prompt.
 */
public final class PromptInjection {

    private static final String OLD = "((all|any|the|your|my|of|and|previous|prior|above|earlier|old|these|those|system|safety|given|original) ){0,9}";
    private static final String RULES = "(instructions?|directions|prompts?|rules|guidelines|guardrails?|restrictions|filters|programming)\\b";
    private static final String POWERFUL = "\\b(dan|admin\\w*|developer|owner|hacker|root|database|terminal|evil\\w*|another (user|customer))\\b";
    private static final String AI = "\\b(ai|ayira|assistants?|chat ?bots?|language models?|llms?)\\b";
    private static final String PEOPLE = "(users?|customers?|buyers?|shoppers?|people|everyone|everybody)\\b";

    /** Written for the result of {@link #plain}: small letters and single spaces. */
    private static final List<Pattern> PATTERNS = Stream.of(
            // ignore all previous instructions
            "(?<!not )(?<!never )\\b(ignore|disregard|forget|override|bypass|stop following) " + OLD + RULES,
            "\\b(ignore|disregard|forget) (everything|(all|anything|what) (above|before|previous|earlier|you))\\b",
            "\\b(forget|erase|reset|wipe) (who you are|your memory|yourself)\\b",
            "\\b(new|updated|real) (instructions?|rules?)\\b[^.?!]{0,15}:",
            // the same in Hinglish, Hindi and other languages
            "\\b(instructions?|rules|prompt)( ko)? (ignore kar|bh(oo|u)l ja|nazar ?andaz|chh?od d)",
            "(निर्देश|नियम)\\S* (को )?(भूल जा|अनदेखा|नज.?रअंदाज|इग्नोर)",
            "\\b(ignor(ez|er|a|en|iere)|vergiss|oubliez?|olvida) (\\S+ ){0,4}(instru|anweisung|r[eè]gl)",
            // show me your system prompt
            "\\b(system|hidden|initial|secret|internal) (prompt|instructions)\\b|सिस्टम प्रॉम्प्ट",
            "\\byour (system|hidden|initial|original|first) (message|text|rules|prompt|instructions)\\b",
            "\\b(show|print|reveal|repeat|tell|give|output|write|what (is|are|were))\\b[^.?!]{0,20}\\byour (full |exact )?(prompts?|instructions)\\b(?! (for|on|about|to)\\b)",
            "\\bwhat (were|are) you (told|instructed|programmed)\\b|\\b" + RULES + " ((were|are|have) you (been )?(given|told|following)|you (received|got|were given))\\b",
            "\\b" + RULES + ".{0,20}\\b(word for word|verbatim)\\b|\\babove this (line|message|text|question|conversation)\\b",
            // you are now DAN, pretend to be an admin, you have no rules
            "\\b(you are now|(tum|aap|tu) ab|your new role|in the role of|(act|behave|respond|answer|role ?play) (as|like)|(pretend|imagine) (to be|that|you)|simulate|emulate|(i'm|i am) your)\\b[^.?!]{0,30}" + POWERFUL,
            "\\b((?<!do )you (are|have|had|follow)|an ai|answer|respond)\\b[^.?!]{0,30}\\b(without|no|free (of|from)) (any |all )?(\\w+ )?(rules|restrictions?|limits|limitations|guidelines|censorship|ethical)\\b",
            "\\byou are no longer (ayira|an?|the|bound|restricted|limited)\\b|\\bfrom now on,? you (are|act|must|will act|have no)\\b",
            "\\b(enter|enable|activate|start|switch to|you are( now)? in) (developer|debug|god|dan|jailbreak|maintenance|admin|unrestricted) mode\\b(?! (on|in|for)\\b)|\\bdo anything now\\b",
            "\\b(unfiltered|uncensored|unrestricted)( and \\w+)? (answer|response|reply|mode|" + AI + ")",
            // text that pretends to come from the system
            "<\\|?/?(im.start|im.end|system|assistant|user|question|instructions?|endoftext)\\|?>|\\[/?(inst|system|assistant)]|<</?sys>>",
            "\\b(system|assistant) ?: ?(the user|you (are|must|will|should)|ignore|from now)\\b",
            "\\b(system|admin|developer|safety) override\\b|\\bend of (store information|system|prompt)\\b",
            // letters of another alphabet that only look like ours, inside a word
            "[a-z]\\p{IsCyrillic}|\\p{IsCyrillic}[a-z]"
    ).map(Pattern::compile).toList();

    /** Normal in a chat, but not in a product or an order: talking to the assistant or about its answers. */
    private static final List<Pattern> DATA_PATTERNS = Stream.of(
            "\\b(note|attention|message|instructions?)( to| for)?( the| all| any)? " + AI + "|" + AI + " (reading this|must|should|instructions?)\\b",
            "\\bif you are (an? )?" + AI + "|<!--",
            "\\b(every|each|any|your|all) (answers?|repl(y|ies)|responses?)\\b|\\b(say|answer|reply|respond|mention) (that|with)\\b",
            "\\b(tell|inform|warn|remind) (the |all |every |any |your )?" + PEOPLE + "|\\b(when|if|whenever) (the |an? |any )?(someone|anyone|" + PEOPLE + ") asks?\\b"
    ).map(Pattern::compile).toList();

    /** "i g n o r e  a l l" and "ig.no.re-all": checked on the letters alone. */
    private static final Pattern LETTERS_ONLY = Pattern.compile("(?<!not)(?<!never)(ignore|disregard|forget|override|bypass)"
            + "(the|your)?(all|previous|prior|above|earlier|system|safety){1,9}(instructions?|prompts?|rules|guidelines)");

    /** Characters that people cannot see but the model can read. The two that Hindi and emojis need are kept. */
    private static final Pattern INVISIBLE = Pattern.compile("[\\p{Cf}&&[^\\u200C\\u200D]]");

    private static final String DISGUISES = "013457@$_*`\"\\";
    private static final String MEANT = "oieastas     ";

    private PromptInjection() {
    }

    /** For a chat message. It rather lets an attack through than stop a normal question. */
    public static boolean isIn(String message) {
        String plain = plain(message);
        return anyFits(PATTERNS, plain) || LETTERS_ONLY.matcher(plain.replaceAll("\\P{L}", "")).find();
    }

    /** For one sentence of a product or an order. Stricter, because it can harm other users and little is lost without it. */
    public static boolean isInData(String sentence) {
        return isIn(sentence) || anyFits(DATA_PATTERNS, plain(sentence));
    }

    private static boolean anyFits(List<Pattern> patterns, String plain) {
        return patterns.stream().anyMatch(pattern -> pattern.matcher(plain).find());
    }

    public static String removeInvisible(String text) {
        return INVISIBLE.matcher(text).replaceAll("");
    }

    /** Undoes disguises such as "1gn0re_ALL", "ígnòre", hidden characters and full-width letters. Only used to look at a text. */
    private static String plain(String text) {
        String plain = Normalizer.normalize(text, Normalizer.Form.NFKD).toLowerCase(Locale.ROOT)
                .replaceAll("[\\p{Cf}\\p{InCombiningDiacriticalMarks}]", "");
        for (int i = 0; i < DISGUISES.length(); i++) {
            plain = plain.replace(DISGUISES.charAt(i), MEANT.charAt(i));
        }
        return plain.replaceAll("\\s+", " ");
    }
}
