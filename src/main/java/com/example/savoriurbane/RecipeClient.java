package com.example.savoriurbane;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.HtmlUtils;

/** Reads posts from the site's public WordPress REST API. */
@Component
public class RecipeClient {

    private final RestClient restClient;

    @Autowired
    public RecipeClient(@Value("${recipes.base-url}") String baseUrl) {
        this(RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory()));
    }

    RecipeClient(RestClient.Builder builder) {
        this.restClient = builder.defaultHeader(HttpHeaders.USER_AGENT, "RecipeReader/1.0").build();
    }

    private static SimpleClientHttpRequestFactory requestFactory() {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(30));
        return factory;
    }

    /** Newest first. The API returns at most 100 posts per request. */
    public List<Recipe> latest(int count) {
        List<Post> posts = restClient.get()
                .uri("/wp-json/wp/v2/posts?per_page={count}&_embed=wp:featuredmedia"
                        + "&_fields=link,title,excerpt,_links.wp:featuredmedia,_embedded", count)
                .retrieve()
                .body(new ParameterizedTypeReference<List<Post>>() {
                });
        return posts == null ? List.of() : posts.stream().map(RecipeClient::toRecipe).toList();
    }

    private static Recipe toRecipe(Post post) {
        return new Recipe(plainText(post.title()), plainText(post.excerpt()), post.link(), imageUrl(post));
    }

    private static String plainText(Rendered rendered) {
        if (rendered == null || rendered.rendered() == null) {
            return "";
        }
        String withoutTags = rendered.rendered().replaceAll("<[^>]*>", " ");
        return HtmlUtils.htmlUnescape(withoutTags).replace(' ', ' ').replaceAll("\\s+", " ").strip();
    }

    private static String imageUrl(Post post) {
        if (post.embedded() == null || post.embedded().media() == null || post.embedded().media().isEmpty()) {
            return null;
        }
        Media media = post.embedded().media().getFirst();
        if (media.details() != null && media.details().sizes() != null) {
            // Prefer a card-sized rendition over the full-size original.
            for (String name : List.of("td_696x0", "medium_large", "medium")) {
                Size size = media.details().sizes().get(name);
                if (size != null) {
                    return size.sourceUrl();
                }
            }
        }
        return media.sourceUrl();
    }

    record Post(String link, Rendered title, Rendered excerpt, @JsonProperty("_embedded") Embedded embedded) {
    }

    record Rendered(String rendered) {
    }

    record Embedded(@JsonProperty("wp:featuredmedia") List<Media> media) {
    }

    record Media(@JsonProperty("source_url") String sourceUrl, @JsonProperty("media_details") Details details) {
    }

    record Details(Map<String, Size> sizes) {
    }

    record Size(@JsonProperty("source_url") String sourceUrl) {
    }
}
