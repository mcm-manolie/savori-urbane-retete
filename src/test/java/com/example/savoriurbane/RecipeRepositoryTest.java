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
        repository.insert(new Recipe(null, "Prăjitură", "100 g făină", "Se coace.", "u1"));
        repository.insert(new Recipe(null, "Supă", "apă", "Se fierbe 100% natural.", "u2"));

        assertThat(repository.count("")).isEqualTo(2);
        assertThat(repository.find("", 1, 50)).extracting(Recipe::title).containsExactly("Supă");
        assertThat(repository.find("prajitura", 0, 50)).extracting(Recipe::title).containsExactly("Prăjitură");
        assertThat(repository.find("FĂINĂ", 0, 50)).extracting(Recipe::title).containsExactly("Prăjitură");
        assertThat(repository.count("100%")).isEqualTo(1);
    }
}
