package com.example.savoriurbane;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

/** Caches the recipe list so that page views do not each call the source site. */
@Service
public class RecipeService {

    static final int RECIPE_COUNT = 100;
    private static final Duration TTL = Duration.ofHours(1);
    private static final Logger log = LoggerFactory.getLogger(RecipeService.class);

    private final RecipeClient client;
    private List<Recipe> cached = List.of();
    private Instant expiresAt = Instant.MIN;

    public RecipeService(RecipeClient client) {
        this.client = client;
    }

    /** Returns the last good list, or an empty one, if the source site cannot be read. */
    public synchronized List<Recipe> latest() {
        if (Instant.now().isAfter(expiresAt)) {
            try {
                cached = client.latest(RECIPE_COUNT);
                expiresAt = Instant.now().plus(TTL);
            } catch (RestClientException e) {
                log.warn("Could not load recipes", e);
            }
        }
        return cached;
    }
}
