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
    void keepsLinksThatSayAici() {
        String html = """
                <div class="easyrecipe"><ul><li class="ingredient">sare</li></ul></div>
                <p>Intro.</p>
                <p>Ceafa merge bine – <a href="https://x.test/ceafa"><strong>rețeta aici</strong></a>. Și <a href="https://x.test/alt">altul</a>.</p>
                <p><a href="//x.test/sosuri">Aici găsiți sosuri</a></p>
                <p>Rău: <a href="javascript:alert(1)">aici</a>.</p>
                """;

        Recipe recipe = RecipeParser.parse("Titlu", html, "url").orElseThrow();

        assertThat(recipe.description()).isEqualTo(
                "Intro.\n\nCeafa merge bine – rețeta aici. Și altul.\n\nAici găsiți sosuri\n\nRău: aici.");
        assertThat(recipe.paragraphs()).flatExtracting(Recipe.Paragraph::segments)
                .filteredOn(segment -> segment.url() != null)
                .containsExactly(new Recipe.Segment("rețeta aici", "https://x.test/ceafa"),
                        new Recipe.Segment("Aici găsiți sosuri", "https://x.test/sosuri"));
    }

    @Test
    void keepsPhotosInPlaceAndDropsAdverts() {
        String html = """
                <div class="easyrecipe"><img src="https://x.test/box.jpg"><ul><li class="ingredient">sare</li></ul></div>
                <p><a href="https://x.test/1.jpg"><img src="https://x.test/1.jpg" alt="Prima  foto"></a></p>
                <p>Unu.</p>
                <p><a href="https://x.test/alta-reteta/"><img src="https://x.test/reclama.jpg"></a></p>
                <p><img src="https://x.test/2.jpg"></p>
                """;

        Recipe recipe = RecipeParser.parse("Titlu", html, "url").orElseThrow();

        assertThat(recipe.description()).isEqualTo("Unu.");
        assertThat(recipe.paragraphs().getFirst().images())
                .containsExactly(new Recipe.Image(0, "https://x.test/1.jpg", "Prima foto"));
        assertThat(recipe.closingImages()).containsExactly(new Recipe.Image(1, "https://x.test/2.jpg", ""));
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
}
