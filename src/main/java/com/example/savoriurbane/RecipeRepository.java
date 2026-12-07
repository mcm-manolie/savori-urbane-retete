package com.example.savoriurbane;

import java.text.Normalizer;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class RecipeRepository {

    /** Matches the search text against the three text columns, ignoring case and Romanian diacritics. */
    private static final String MATCHES = " WHERE TRANSLATE(LOWER(title || ' ' || ingredients || ' ' || description),"
            + " 'ăâîșşțţ', 'aaisstt') LIKE :pattern";

    private final JdbcClient jdbc;

    public RecipeRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** One page of rows. A blank search matches everything. */
    public List<Recipe> find(String search, int offset, int limit) {
        String where = search.isBlank() ? "" : MATCHES;
        return jdbc.sql("SELECT id, title, ingredients, description, source_url FROM recipe" + where
                        + " ORDER BY id LIMIT :limit OFFSET :offset")
                .param("pattern", pattern(search))
                .param("limit", limit)
                .param("offset", offset)
                .query(Recipe.class)
                .list();
    }

    public int count(String search) {
        String where = search.isBlank() ? "" : MATCHES;
        return jdbc.sql("SELECT COUNT(*) FROM recipe" + where)
                .param("pattern", pattern(search))
                .query(Integer.class)
                .single();
    }

    public Set<String> sourceUrls() {
        return new HashSet<>(jdbc.sql("SELECT source_url FROM recipe").query(String.class).list());
    }

    public void insert(Recipe recipe) {
        jdbc.sql("INSERT INTO recipe (title, ingredients, description, source_url) VALUES (?, ?, ?, ?)")
                .params(recipe.title(), recipe.ingredients(), recipe.description(), recipe.sourceUrl())
                .update();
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
