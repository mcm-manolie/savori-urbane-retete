package com.example.savoriurbane;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RecipeParserTest {

    @Test
    void splitsPostIntoIngredientsAndDescription() {
        String html = """
                <p>Intro <img src="a.jpg"></p>
                <div class="easyrecipe">
                  <div class="ERSIngredients"><div class="ERSIngredientsHeader">Ingrediente</div>
                    <div class="ERSSectionHead">Aluat</div>
                    <ul><li class="ingredient">100 g făină</li><li class="ingredient">1 ou</li></ul></div>
                </div>
                <h2>Mod de preparare</h2>
                <p>Se amestecă totul. <a href="x">Detalii</a></p>
                <p><a href="y">Alte rețete aici</a></p>
                """;

        Recipe recipe = RecipeParser.parse("Titlu", html, "url").orElseThrow();

        assertThat(recipe.ingredientList()).containsExactly("Aluat", "100 g făină", "1 ou");
        assertThat(recipe.description()).isEqualTo("Intro\n\nMod de preparare\n\nSe amestecă totul. Detalii");
    }

    @Test
    void ignoresPostWithoutIngredients() {
        assertThat(RecipeParser.parse("T", "<p>Aniversare</p>", "url")).isEmpty();
    }

    @Test
    void ignoresListsOfRecipes() {
        String html = "<ul><li class='ingredient'>sare</li></ul>";

        assertThat(RecipeParser.parse("10 Retete de muraturi pentru iarna", html, "url")).isEmpty();
        assertThat(RecipeParser.parse("Sarmale de post în 3 REȚETE", html, "url")).isEmpty();
        assertThat(RecipeParser.parse("Afinată de casă rețeta de lichior", html, "url")).isPresent();
    }

    @Test
    void readsIndexLinksInOrder() {
        String html = "<p><a href='skip'>A</a></p><ul><li><strong><a href='u1'>1</a></strong></li>"
                + "<li><strong><a href='u2'>2</a></strong></li></ul>";

        assertThat(RecipeParser.indexLinks(html)).containsExactly("u1", "u2");
    }
}
