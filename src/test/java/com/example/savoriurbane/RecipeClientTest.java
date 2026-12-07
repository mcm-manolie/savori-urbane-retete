package com.example.savoriurbane;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class RecipeClientTest {

    @Test
    void mapsPostsToRecipes() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://example.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(queryParam("per_page", "100")).andRespond(withSuccess("""
                [{"link":"https://example.test/a",
                  "title":{"rendered":"Sos &#8211; rapid"},
                  "excerpt":{"rendered":"<p>Foarte bun.&nbsp;</p>\\n"},
                  "_embedded":{"wp:featuredmedia":[{"source_url":"full.jpg",
                      "media_details":{"sizes":{"medium":{"source_url":"medium.jpg"}}}}]}},
                 {"link":"https://example.test/b","title":{"rendered":"B"},"excerpt":{"rendered":""}}]
                """, MediaType.APPLICATION_JSON));

        assertThat(new RecipeClient(builder).latest(100)).containsExactly(
                new Recipe("Sos – rapid", "Foarte bun.", "https://example.test/a", "medium.jpg"),
                new Recipe("B", "", "https://example.test/b", null));
        server.verify();
    }
}
