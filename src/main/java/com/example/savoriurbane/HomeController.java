package com.example.savoriurbane;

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
            @RequestParam(defaultValue = "1") int page, Model model) {
        int total = recipes.count(q);
        int pages = Math.max(1, (total + PAGE_SIZE - 1) / PAGE_SIZE);
        int current = Math.clamp(page, 1, pages);
        model.addAttribute("recipes", recipes.find(q, (current - 1) * PAGE_SIZE, PAGE_SIZE));
        model.addAttribute("q", q);
        model.addAttribute("total", total);
        model.addAttribute("page", current);
        model.addAttribute("pages", pages);
        return "home";
    }
}
