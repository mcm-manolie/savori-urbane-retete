package com.example.savoriurbane;

import java.util.List;

/** One row of the {@code recipe} table. {@code ingredients} holds one ingredient per line. */
public record Recipe(Long id, String title, String ingredients, String description, String sourceUrl,
        boolean favorite, Integer rating) {

    public List<String> ingredientList() {
        return ingredients.lines().toList();
    }
}
