package com.example.savoriurbane;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class HomeController {

    static final int PAGE_SIZE = 50;

    private final RecipeRepository recipes;

    public HomeController(RecipeRepository recipes) {
        this.recipes = recipes;
    }

    @GetMapping("/")
    public String home(@RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "false") boolean favorites,
            @RequestParam(defaultValue = "1") int page, Model model, HttpServletResponse response) {
        // Going back from a recipe page must show the notes just saved there.
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        int total = recipes.count(q, favorites);
        int pages = Math.max(1, (total + PAGE_SIZE - 1) / PAGE_SIZE);
        int current = Math.clamp(page, 1, pages);
        model.addAttribute("recipes", recipes.find(q, favorites, (current - 1) * PAGE_SIZE, PAGE_SIZE));
        model.addAttribute("q", q);
        model.addAttribute("favorites", favorites);
        model.addAttribute("total", total);
        model.addAttribute("page", current);
        model.addAttribute("pages", pages);
        return "home";
    }
}
