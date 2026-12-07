package com.example.savoriurbane;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class RecipeRepository {

    private final JdbcClient jdbc;

    public RecipeRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Recipe> findAll() {
        return jdbc.sql("SELECT id, title, ingredients, description, source_url FROM recipe ORDER BY id")
                .query(Recipe.class)
                .list();
    }

    public int count() {
        return jdbc.sql("SELECT COUNT(*) FROM recipe").query(Integer.class).single();
    }

    public boolean exists(String sourceUrl) {
        return jdbc.sql("SELECT COUNT(*) FROM recipe WHERE source_url = ?")
                .param(sourceUrl)
                .query(Integer.class)
                .single() > 0;
    }

    public void insert(Recipe recipe) {
        jdbc.sql("INSERT INTO recipe (title, ingredients, description, source_url) VALUES (?, ?, ?, ?)")
                .params(recipe.title(), recipe.ingredients(), recipe.description(), recipe.sourceUrl())
                .update();
    }
}
