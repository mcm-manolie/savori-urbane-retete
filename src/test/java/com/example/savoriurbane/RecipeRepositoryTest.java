package com.example.savoriurbane;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = { "spring.datasource.url=jdbc:h2:mem:repo;MODE=PostgreSQL",
        "recipes.import-when-empty=false" })
class RecipeRepositoryTest {

    @Autowired
    RecipeRepository repository;

    @Test
    void searchesAndPages() {
        repository.insert(new Recipe(null, "Prăjitură", "100 g făină", "Se coace.", "u1", false));
        repository.insert(new Recipe(null, "Supă", "apă", "Se fierbe 100% natural.", "u2", false));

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
    }
}
