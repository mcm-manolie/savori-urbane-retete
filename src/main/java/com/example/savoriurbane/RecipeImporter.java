package com.example.savoriurbane;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.HtmlUtils;

/**
 * On startup, fills the database from the site's A-Z recipe list until it holds
 * {@code recipes.import-limit} recipes. Recipes already stored are not fetched again.
 */
@Component
public class RecipeImporter implements ApplicationRunner {

    private static final String INDEX_SLUG = "lista-retete-de-la-a-la-z";
    private static final Duration PAUSE = Duration.ofMillis(500);
    private static final Logger log = LoggerFactory.getLogger(RecipeImporter.class);

    private final RecipeRepository repository;
    private final RestClient restClient;
    private final int limit;

    public RecipeImporter(RecipeRepository repository,
            @Value("${recipes.base-url}") String baseUrl,
            @Value("${recipes.import-limit}") int limit) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(60));
        this.repository = repository;
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.USER_AGENT, "RecipeReader/1.0")
                .build();
        this.limit = limit;
    }

    @Override
    public void run(ApplicationArguments args) throws InterruptedException {
        int stored = repository.count();
        if (stored >= limit) {
            return;
        }
        try {
            for (String link : RecipeParser.indexLinks(fetch("pages", INDEX_SLUG).orElseThrow().content().rendered())) {
                if (stored >= limit) {
                    break;
                }
                if (repository.exists(link)) {
                    continue;
                }
                Thread.sleep(PAUSE);
                Optional<Recipe> recipe = fetch("posts", slug(link)).flatMap(post -> RecipeParser.parse(
                        HtmlUtils.htmlUnescape(post.title().rendered()), post.content().rendered(), link));
                if (recipe.isPresent()) {
                    repository.insert(recipe.get());
                    stored++;
                    log.info("Imported {}/{}: {}", stored, limit, recipe.get().title());
                } else {
                    log.info("Skipped, not a single recipe: {}", link);
                }
            }
        } catch (RestClientException e) {
            // The app still serves what is stored; the next start resumes the import.
            log.warn("Import stopped at {} recipes", stored, e);
        }
    }

    private Optional<Post> fetch(String type, String slug) {
        List<Post> found = restClient.get()
                .uri("/wp-json/wp/v2/{type}?slug={slug}&_fields=title,content", type, slug)
                .retrieve()
                .body(new ParameterizedTypeReference<List<Post>>() {
                });
        return found == null ? Optional.empty() : found.stream().findFirst();
    }

    private static String slug(String link) {
        String[] parts = URI.create(link).getRawPath().split("/");
        return parts[parts.length - 1];
    }

    record Post(Rendered title, Rendered content) {
    }

    record Rendered(String rendered) {
    }
}
