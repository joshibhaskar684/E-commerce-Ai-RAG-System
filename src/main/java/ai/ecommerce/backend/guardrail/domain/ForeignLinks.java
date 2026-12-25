package ai.ecommerce.backend.guardrail.domain;

import java.util.regex.Pattern;

/**
 * Removes pictures and links to other websites from an answer. Our websites show answers as Markdown, and a browser
 * loads a picture at once. An order hidden in a product text could use that to send the user's data to a stranger,
 * or to send the user to a fake refund page.
 */
public final class ForeignLinks {

    /** Not quicksin.in.evil.com and not quicksin.in@evil.com */
    private static final String OUR_SITE = "(?:www\\.)?quicksin\\.in(?![\\w@:\\\\-]|\\.\\w)";
    private static final String REST = "[^\\s)>\\]]*";

    /** The start of a picture: ![text](address) */
    private static final Pattern PICTURE = Pattern.compile("!(?=\\[)");
    /** The address of a link: [text](address) */
    private static final Pattern LINK_ADDRESS = Pattern.compile("(?i)(?<=])\\((?!\\s*https?://" + OUR_SITE + ")[^)]*\\)?");
    /** An address that is used further up: [1]: address */
    private static final Pattern FOOTNOTE = Pattern.compile("(?m)^[ >]*\\[[^]\\n]+]:.*$");
    /** https://example.com, //example.com, www.example.com and example.com */
    private static final Pattern ADDRESS = Pattern.compile(
            "(?i:(?:\\b[a-z]+:)?//|\\b(?=www\\.))(?!(?i:" + OUR_SITE + "))" + REST
                    + "|(?<![\\w@./-])(?!(?i:" + OUR_SITE + "))(?:(?=[\\w-]*[a-zA-Z])[\\w-]++\\.){1,9}"
                    + "(?:com|in|net|org|co|io|me|ly|info|shop|store|online|site|xyz|link|app)\\b" + REST);

    private ForeignLinks() {
    }

    public static String removeFrom(String text) {
        String result = PICTURE.matcher(text).replaceAll("");
        result = FOOTNOTE.matcher(result).replaceAll("");
        result = LINK_ADDRESS.matcher(result).replaceAll("");
        return ADDRESS.matcher(result).replaceAll("(link removed)");
    }
}
