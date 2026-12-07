package com.example.savoriurbane;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final RecipeRepository recipes;

    public HomeController(RecipeRepository recipes) {
        this.recipes = recipes;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("recipes", recipes.findAll());
        return "home";
    }
}
