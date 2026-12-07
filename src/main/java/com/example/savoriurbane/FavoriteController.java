package com.example.savoriurbane;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Turns a recipe's star on and off. */
@RestController
@RequestMapping("/recipes/{id}/favorite")
public class FavoriteController {

    private final RecipeRepository recipes;

    public FavoriteController(RecipeRepository recipes) {
        this.recipes = recipes;
    }

    @PutMapping
    public ResponseEntity<Void> add(@PathVariable long id) {
        return set(id, true);
    }

    @DeleteMapping
    public ResponseEntity<Void> remove(@PathVariable long id) {
        return set(id, false);
    }

    private ResponseEntity<Void> set(long id, boolean favorite) {
        return recipes.setFavorite(id, favorite)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}
