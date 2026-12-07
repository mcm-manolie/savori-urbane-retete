package com.example.savoriurbane;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class RecipeRepository {

    private static final String SELECT =
            "SELECT id, title, ingredients, description, source_url, favorite, rating, notes, description_links, description_images"
            + " FROM recipe";

    /** Matches the search text against the three text columns, ignoring case and Romanian diacritics. */
    private static final String MATCHES = "TRANSLATE(LOWER(title || ' ' || ingredients || ' ' || description),"
            + " 'ăâîșşțţ', 'aaisstt') LIKE :pattern";

    private static final String MARKED_FIRST =
            "CASE WHEN favorite OR rating IS NOT NULL OR notes IS NOT NULL THEN 0 ELSE 1 END";

    private final JdbcClient jdbc;

    public RecipeRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * One page of rows. A blank search matches everything, in id order. A search lists the
     * recipes the user has marked (favorite, rated or with notes) before the others.
     */
    public List<Recipe> find(String search, boolean favoritesOnly, int offset, int limit) {
        return jdbc.sql(SELECT + where(search, favoritesOnly)
                        + (search.isBlank() ? " ORDER BY id" : " ORDER BY " + MARKED_FIRST + ", id")
                        + " LIMIT :limit OFFSET :offset")
                .param("pattern", pattern(search))
                .param("limit", limit)
                .param("offset", offset)
                .query(Recipe.class)
                .list();
    }

    public Optional<Recipe> findById(long id) {
        return jdbc.sql(SELECT + " WHERE id = ?")
                .param(id)
                .query(Recipe.class)
                .optional();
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

    /** Blank notes are stored as null. Returns false when there is no recipe with that id. */
    public boolean setNotes(long id, String notes) {
        return jdbc.sql("UPDATE recipe SET notes = ? WHERE id = ?")
                .params(notes == null || notes.isBlank() ? null : notes.strip(), id)
                .update() > 0;
    }

    /** Takes the recipe off the list. Returns false when there is no recipe with that id. */
    public boolean hide(long id) {
        return jdbc.sql("UPDATE recipe SET hidden = TRUE WHERE id = ?")
                .param(id)
                .update() > 0;
    }

    /** Of every stored recipe, hidden ones included. */
    public Set<String> sourceUrls() {
        return new HashSet<>(jdbc.sql("SELECT source_url FROM recipe").query(String.class).list());
    }

    public void insert(Recipe recipe) {
        jdbc.sql("INSERT INTO recipe"
                        + " (title, ingredients, description, description_links, description_images, source_url)"
                        + " VALUES (?, ?, ?, ?, ?, ?)")
                .params(recipe.title(), recipe.ingredients(), recipe.description(), recipe.descriptionLinks(),
                        recipe.descriptionImages(), recipe.sourceUrl())
                .update();
    }

    /** Replaces what came from the site, found by address. Favorites, ratings and notes are kept. */
    public void refresh(Recipe recipe) {
        jdbc.sql("UPDATE recipe SET title = ?, ingredients = ?, description = ?, description_links = ?,"
                        + " description_images = ?"
                        + " WHERE source_url = ?")
                .params(recipe.title(), recipe.ingredients(), recipe.description(), recipe.descriptionLinks(),
                        recipe.descriptionImages(), recipe.sourceUrl())
                .update();
    }

    private static String where(String search, boolean favoritesOnly) {
        List<String> conditions = new ArrayList<>();
        conditions.add("NOT hidden");
        if (!search.isBlank()) {
            conditions.add(MATCHES);
        }
        if (favoritesOnly) {
            conditions.add("favorite");
        }
        return " WHERE " + String.join(" AND ", conditions);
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
