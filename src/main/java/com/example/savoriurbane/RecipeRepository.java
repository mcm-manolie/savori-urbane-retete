package com.example.savoriurbane;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class RecipeRepository {

    /** Matches the search text against the three text columns, ignoring case and Romanian diacritics. */
    private static final String MATCHES = "TRANSLATE(LOWER(title || ' ' || ingredients || ' ' || description),"
            + " 'ăâîșşțţ', 'aaisstt') LIKE :pattern";

    private final JdbcClient jdbc;

    public RecipeRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** One page of rows. A blank search matches everything. */
    public List<Recipe> find(String search, boolean favoritesOnly, int offset, int limit) {
        return jdbc.sql("SELECT id, title, ingredients, description, source_url, favorite, rating FROM recipe"
                        + where(search, favoritesOnly)
                        + " ORDER BY id LIMIT :limit OFFSET :offset")
                .param("pattern", pattern(search))
                .param("limit", limit)
                .param("offset", offset)
                .query(Recipe.class)
                .list();
    }

    public int count(String search, boolean favoritesOnly) {
        return jdbc.sql("SELECT COUNT(*) FROM recipe" + where(search, favoritesOnly))
                .param("pattern", pattern(search))
                .query(Integer.class)
                .single();
    }

    /** Returns false when there is no recipe with that id. */
    public boolean setFavorite(long id, boolean favorite) {
        return jdbc.sql("UPDATE recipe SET favorite = ? WHERE id = ?")
                .params(favorite, id)
                .update() > 0;
    }

    /** A null rating clears it. Returns false when there is no recipe with that id. */
    public boolean setRating(long id, Integer rating) {
        return jdbc.sql("UPDATE recipe SET rating = ? WHERE id = ?")
                .params(rating, id)
                .update() > 0;
    }

    public Set<String> sourceUrls() {
        return new HashSet<>(jdbc.sql("SELECT source_url FROM recipe").query(String.class).list());
    }

    public void insert(Recipe recipe) {
        jdbc.sql("INSERT INTO recipe (title, ingredients, description, source_url) VALUES (?, ?, ?, ?)")
                .params(recipe.title(), recipe.ingredients(), recipe.description(), recipe.sourceUrl())
                .update();
    }

    private static String where(String search, boolean favoritesOnly) {
        List<String> conditions = new ArrayList<>();
        if (!search.isBlank()) {
            conditions.add(MATCHES);
        }
        if (favoritesOnly) {
            conditions.add("favorite");
        }
        return conditions.isEmpty() ? "" : " WHERE " + String.join(" AND ", conditions);
    }

    private static String pattern(String search) {
        String plain = Normalizer.normalize(search.strip().toLowerCase(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + plain + "%";
    }
}
