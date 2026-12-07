package com.example.savoriurbane;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.server.ResponseStatusException;

/** The page of one recipe, saving the notes written there, and removing it from the list. */
@Controller
public class RecipeController {

    static final int MAX_NOTES = 5000;

    private final RecipeRepository recipes;

    public RecipeController(RecipeRepository recipes) {
        this.recipes = recipes;
    }

    /** The search parameters are only carried along, to link back to the same view of the table. */
    @GetMapping("/recipes/{id}")
    public String show(@PathVariable long id,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "false") boolean favorites,
            @RequestParam(defaultValue = "1") int page, Model model) {
        model.addAttribute("recipe", recipes.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
        model.addAttribute("q", q);
        model.addAttribute("favorites", favorites);
        model.addAttribute("page", page);
        model.addAttribute("maxNotes", MAX_NOTES);
        return "recipe";
    }

    @DeleteMapping("/recipes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable long id) {
        if (!recipes.hide(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    /** An empty body removes the notes. */
    @PutMapping(path = "/recipes/{id}/notes", consumes = "text/plain")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void saveNotes(@PathVariable long id, @RequestBody(required = false) String notes) {
        if (notes != null && notes.length() > MAX_NOTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        if (!recipes.setNotes(id, notes)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }
}
