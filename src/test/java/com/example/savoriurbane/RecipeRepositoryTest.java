package com.example.savoriurbane;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

@SpringBootTest(properties = { "spring.datasource.url=jdbc:h2:mem:repo;MODE=PostgreSQL",
        "recipes.import-when-empty=false" })
class RecipeRepositoryTest {

    @Autowired
    RecipeRepository repository;

    @Test
    void searchesAndPages() {
        repository.insert(new Recipe(null, "Prăjitură", "100 g făină", "Se coace.", "u1", false, null, null, null, null));
        repository.insert(new Recipe(null, "Supă", "apă", "Se fierbe 100% natural.", "u2", false, null, null, null, null));

        assertThat(repository.count("", false)).isEqualTo(2);
        assertThat(repository.find("", false, 1, 50)).extracting(Recipe::title).containsExactly("Supă");
        assertThat(repository.find("prajitura", false, 0, 50)).extracting(Recipe::title).containsExactly("Prăjitură");
        assertThat(repository.find("FĂINĂ", false, 0, 50)).extracting(Recipe::title).containsExactly("Prăjitură");
        assertThat(repository.count("100%", false)).isEqualTo(1);

        long soup = repository.find("supa", false, 0, 1).getFirst().id();
        assertThat(repository.setFavorite(soup, true)).isTrue();
        assertThat(repository.find("", true, 0, 50)).extracting(Recipe::title).containsExactly("Supă");
        assertThat(repository.count("prajitura", true)).isZero();
        repository.setFavorite(soup, false);
        assertThat(repository.count("", true)).isZero();
        assertThat(repository.setFavorite(-1, true)).isFalse();

        assertThat(repository.setRating(soup, 4)).isTrue();
        assertThat(repository.find("supa", false, 0, 1).getFirst().rating()).isEqualTo(4);
        assertThatThrownBy(() -> repository.setRating(soup, 6)).isInstanceOf(DataIntegrityViolationException.class);
        repository.setRating(soup, null);
        assertThat(repository.find("supa", false, 0, 1).getFirst().rating()).isNull();

        assertThat(repository.setNotes(soup, "  Mai puțină sare.\n")).isTrue();
        assertThat(repository.findById(soup).orElseThrow().notes()).isEqualTo("Mai puțină sare.");
        repository.setNotes(soup, "   ");
        assertThat(repository.findById(soup).orElseThrow().notes()).isNull();

        repository.setNotes(soup, "bună");
        repository.setRating(soup, 5);
        repository.setFavorite(soup, true);
        repository.refresh(new Recipe(null, "Supă", "apă", "Text nou", "u2", false, null, null, "0 4 https://x.test",
                "0 https://x.test/a.jpg Foto"));
        Recipe refreshed = repository.findById(soup).orElseThrow();
        assertThat(refreshed.description()).isEqualTo("Text nou");
        assertThat(refreshed.descriptionLinks()).isEqualTo("0 4 https://x.test");
        assertThat(refreshed.descriptionImages()).isEqualTo("0 https://x.test/a.jpg Foto");
        assertThat(refreshed.notes()).isEqualTo("bună");
        assertThat(refreshed.rating()).isEqualTo(5);
        assertThat(refreshed.favorite()).isTrue();
    }

    @Test
    void searchListsMarkedRecipesFirst() {
        for (String name : new String[] { "unu", "doi", "trei", "patru" }) {
            repository.insert(new Recipe(null, "Zacusca " + name, "x", "y", "z-" + name, false, null, null, null,
                    null));
        }
        repository.setFavorite(id("doi"), true);
        repository.setRating(id("trei"), 2);
        repository.setNotes(id("patru"), "de refăcut");

        assertThat(repository.find("zacusca", false, 0, 50)).extracting(Recipe::title)
                .containsExactly("Zacusca doi", "Zacusca trei", "Zacusca patru", "Zacusca unu");
        // The order holds across pages, and does not apply without a search.
        assertThat(repository.find("zacusca", false, 3, 50)).extracting(Recipe::title)
                .containsExactly("Zacusca unu");
        assertThat(repository.find("", false, 0, 50)).extracting(Recipe::id).isSorted();
    }

    @Test
    void hiddenRecipesLeaveTheListButStayStored() {
        repository.insert(new Recipe(null, "Gogoși", "x", "y", "g-1", false, null, null, null, null));
        long id = repository.find("gogosi", false, 0, 1).getFirst().id();
        repository.setFavorite(id, true);

        assertThat(repository.hide(id)).isTrue();

        assertThat(repository.find("gogosi", false, 0, 50)).isEmpty();
        assertThat(repository.count("gogosi", true)).isZero();
        assertThat(repository.find("", false, 0, 50)).extracting(Recipe::id).doesNotContain(id);
        assertThat(repository.sourceUrls()).contains("g-1");
        assertThat(repository.hide(-1)).isFalse();
    }

    private long id(String name) {
        return repository.find("zacusca " + name, false, 0, 1).getFirst().id();
    }
}
