package com.example.savoriurbane;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

/** Turns the HTML of the site's pages into database values. */
final class RecipeParser {

    private static final String BLOCKS = "h2, h3, h4, p, li";

    /** The plural "re\u021bete"; a single recipe is titled "re\u021beta". */
    private static final Pattern PLURAL_RECIPES = Pattern.compile("\\bretete\\b");

    private static final Pattern AICI = Pattern.compile("(?i)\\baici\\b");
    private static final Pattern MARKER = Pattern.compile("\uE000(\\d+)\uE001([^\uE000-\uE002]*)\uE002");
    private static final String MARKED = "data-marked";
    private static final Pattern IMAGE_FILE = Pattern.compile("(?i)\\.(jpe?g|png|gif|webp)(\\?.*)?$");

    private RecipeParser() {
    }

    /** Whether the title announces a collection of recipes, with or without diacritics. */
    static boolean isRecipeList(String title) {
        String plain = Normalizer.normalize(title, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return PLURAL_RECIPES.matcher(plain.toLowerCase()).find();
    }

    /** Empty for a list of recipes, or a post with no ingredient list. */
    static Optional<Recipe> parse(String title, String html, String sourceUrl) {
        Document doc = Jsoup.parseBodyFragment(html);
        List<String> ingredients = doc.select(".ERSSectionHead:not(.ERSInstructions *), li.ingredient")
                .eachText();
        if (isRecipeList(title) || doc.select("li.ingredient").isEmpty()) {
            return Optional.empty();
        }

        List<String> urls = markLinks(doc);

        // Some posts keep the method inside the recipe box; save it before dropping the box.
        List<String> boxed = doc.select(".easyrecipe .ERSInstructions li, .easyrecipe .ERSNotes").eachText();
        doc.select(".easyrecipe, iframe, script, style").remove();

        List<String> paragraphs = new ArrayList<>();
        List<String> images = new ArrayList<>();
        for (Element block : doc.select(BLOCKS + ", img")) {
            if (block.is("img")) {
                String url = webAddress(block.attr("src"));
                if (url != null && !isPromo(block)) {
                    String alt = block.attr("alt").replaceAll("\\s+", " ").strip();
                    images.add(new Recipe.Image(paragraphs.size(), url, alt).format());
                }
                continue;
            }
            boolean nested = block.parents().stream().anyMatch(parent -> parent.is("p, li"));
            String text = block.text().replace(' ', ' ').strip();
            // A block that is nearly all link text points to another article; "aici" links are wanted.
            boolean promo = block.select("a[" + MARKED + "]").isEmpty()
                    && block.select("a").text().length() > text.length() * 0.6;
            if (!nested && !text.isEmpty() && !promo) {
                paragraphs.add(text);
            }
        }
        paragraphs.addAll(boxed);

        // Turn the markers into link positions, leaving plain text behind.
        String marked = String.join("\n\n", paragraphs);
        StringBuilder description = new StringBuilder();
        List<String> links = new ArrayList<>();
        Matcher matcher = MARKER.matcher(marked);
        int copied = 0;
        while (matcher.find()) {
            description.append(marked, copied, matcher.start());
            String label = matcher.group(2);
            int start = description.length() + label.length() - label.stripLeading().length();
            description.append(label);
            int end = start + label.strip().length();
            links.add(new Recipe.Link(start, end, urls.get(Integer.parseInt(matcher.group(1)))).format());
            copied = matcher.end();
        }
        description.append(marked.substring(copied));

        return Optional.of(new Recipe(null, title, String.join("\n", ingredients), description.toString(),
                sourceUrl, false, null, null, links.isEmpty() ? null : String.join("\n", links),
                images.isEmpty() ? null : String.join("\n", images)));
    }

    /**
     * Surrounds the text of each web link that says "aici" with private-use characters, so that its
     * place can be found again after the HTML is flattened. Returns the addresses, by marker number.
     */
    private static List<String> markLinks(Document doc) {
        List<String> urls = new ArrayList<>();
        for (Element link : doc.select("a[href]")) {
            String url = webAddress(link.attr("href"));
            if (url != null && AICI.matcher(link.text()).find()) {
                link.prependText("\uE000" + urls.size() + "\uE001").appendText("\uE002").attr(MARKED, true);
                urls.add(url);
            }
        }
        return urls;
    }

    /** A photo that links to another page advertises a different article. */
    private static boolean isPromo(Element image) {
        Element link = image.closest("a[href]");
        return link != null && !IMAGE_FILE.matcher(link.attr("href")).find();
    }

    /** Null unless the value is a web address. */
    private static String webAddress(String value) {
        String url = value.strip().replace(" ", "%20");
        if (url.startsWith("//")) {
            url = "https:" + url;
        }
        return url.matches("(?i)https?://.+") ? url : null;
    }
}
