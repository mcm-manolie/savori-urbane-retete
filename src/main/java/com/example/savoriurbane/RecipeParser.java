package com.example.savoriurbane;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

/** Turns the HTML of the site's pages into database values. */
final class RecipeParser {

    private static final String BLOCKS = "h2, h3, h4, p, li";

    /** The plural "re\u021bete"; a single recipe is titled "re\u021beta". */
    private static final Pattern PLURAL_RECIPES = Pattern.compile("\\bretete\\b");

    private RecipeParser() {
    }

    /** Recipe links on the A-Z page, in the order listed. */
    static List<String> indexLinks(String html) {
        return Jsoup.parseBodyFragment(html).select("li > strong > a[href]").eachAttr("href");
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

        // Some posts keep the method inside the recipe box; save it before dropping the box.
        List<String> boxed = doc.select(".easyrecipe .ERSInstructions li, .easyrecipe .ERSNotes").eachText();
        doc.select(".easyrecipe, img, iframe, script, style").remove();

        List<String> paragraphs = new ArrayList<>();
        for (Element block : doc.select(BLOCKS)) {
            boolean nested = block.parents().stream().anyMatch(parent -> parent.is("p, li"));
            String text = block.text().replace(' ', ' ').strip();
            // A block that is nearly all link text points to another article.
            boolean promo = block.select("a").text().length() > text.length() * 0.6;
            if (!nested && !text.isEmpty() && !promo) {
                paragraphs.add(text);
            }
        }
        paragraphs.addAll(boxed);

        return Optional.of(new Recipe(null, title, String.join("\n", ingredients),
                String.join("\n\n", paragraphs), sourceUrl));
    }
}
