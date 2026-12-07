package com.example.savoriurbane;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final RecipeService recipes;

    public HomeController(RecipeService recipes) {
        this.recipes = recipes;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("recipes", recipes.latest());
        return "home";
    }
}
