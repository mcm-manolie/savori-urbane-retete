package com.example.savoriurbane;

import java.time.Duration;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.HtmlUtils;

/**
 * Copies every recipe on the site into the database, 100 posts per request, in title order.
 * Runs on startup when the table is empty or {@code recipes.import=true}, adding what is missing.
 * With {@code recipes.refresh=true} it also re-reads the text of the recipes already stored.
 */
@Component
public class RecipeImporter implements ApplicationRunner {

    private static final int ATTEMPTS = 3;
    private static final Duration PAUSE = Duration.ofSeconds(1);
    private static final Logger log = LoggerFactory.getLogger(RecipeImporter.class);

    private final RecipeRepository repository;
    private final RestClient restClient;
    private final boolean requested;
    private final boolean enabled;
    private final boolean refresh;

    public RecipeImporter(RecipeRepository repository,
            @Value("${recipes.base-url}") String baseUrl,
            @Value("${recipes.import:false}") boolean requested,
            @Value("${recipes.import-when-empty:true}") boolean enabled,
            @Value("${recipes.refresh:false}") boolean refresh) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofMinutes(2));
        this.repository = repository;
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.USER_AGENT, "RecipeReader/1.0")
                .build();
        this.requested = requested;
        this.enabled = enabled;
        this.refresh = refresh;
    }

    @Override
    public void run(ApplicationArguments args) throws InterruptedException {
        if (requested || refresh || (enabled && repository.count("", false) == 0)) {
            importAll();
        }
    }

    private void importAll() throws InterruptedException {
        Set<String> stored = repository.sourceUrls();
        int added = 0;
        int refreshed = 0;
        int skipped = 0;
        int pages = 1;
        for (int page = 1; page <= pages; page++) {
            ResponseEntity<List<Post>> response = fetch(page);
            if (response == null) {
                log.warn("Import stopped at page {}. Run again with recipes.import=true to finish.", page);
                break;
            }
            pages = Integer.parseInt(response.getHeaders().getFirst("X-WP-TotalPages"));
            for (Post post : response.getBody()) {
                boolean known = stored.contains(post.link());
                if (known && !refresh) {
                    continue;
                }
                var recipe = RecipeParser.parse(HtmlUtils.htmlUnescape(post.title().rendered()),
                        post.content().rendered(), post.link());
                if (recipe.isPresent() && known) {
                    repository.refresh(recipe.get());
                    refreshed++;
                } else if (recipe.isPresent()) {
                    repository.insert(recipe.get());
                    stored.add(post.link());
                    added++;
                } else {
                    skipped++;
                }
            }
            log.info("Import page {}/{}: {} added, {} skipped so far", page, pages, added, skipped);
            Thread.sleep(PAUSE);
        }
        log.info("Import finished: {} added, {} refreshed, {} skipped, {} stored", added, refreshed, skipped,
                repository.count("", false));
    }

    /** Null when the page could not be read after several attempts. */
    private ResponseEntity<List<Post>> fetch(int page) throws InterruptedException {
        for (int attempt = 1; attempt <= ATTEMPTS; attempt++) {
            try {
                return restClient.get()
                        .uri("/wp-json/wp/v2/posts?per_page=100&page={page}&orderby=title&order=asc"
                                + "&_fields=link,title,content", page)
                        .retrieve()
                        .toEntity(new ParameterizedTypeReference<List<Post>>() {
                        });
            } catch (RestClientException e) {
                log.warn("Page {}, attempt {} failed: {}", page, attempt, e.getMessage());
                Thread.sleep(PAUSE.multipliedBy(5));
            }
        }
        return null;
    }

    record Post(String link, Rendered title, Rendered content) {
    }

    record Rendered(String rendered) {
    }
}
