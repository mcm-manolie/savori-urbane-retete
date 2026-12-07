package com.example.savoriurbane;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Sets or clears a recipe's rating, from 1 to 5. */
@RestController
@RequestMapping("/recipes/{id}/rating")
public class RatingController {

    private final RecipeRepository recipes;

    public RatingController(RecipeRepository recipes) {
        this.recipes = recipes;
    }

    @PutMapping
    public ResponseEntity<Void> rate(@PathVariable long id, @RequestParam int value) {
        if (value < 1 || value > 5) {
            return ResponseEntity.badRequest().build();
        }
        return set(id, value);
    }

    @DeleteMapping
    public ResponseEntity<Void> clear(@PathVariable long id) {
        return set(id, null);
    }

    private ResponseEntity<Void> set(long id, Integer rating) {
        return recipes.setRating(id, rating)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}
