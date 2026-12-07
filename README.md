# savori-urbane

A Spring Boot web app that stores recipes from the
[savoriurbane.com](https://savoriurbane.com/lista-retete-de-la-a-la-z/)
in a local PostgreSQL database and shows the table on its home page.

Requires Java 21 and PostgreSQL. Maven is provided by the wrapper.

    brew install postgresql@18
    brew services start postgresql@18
    $(brew --prefix postgresql@18)/bin/createdb savori_urbane

    ./mvnw spring-boot:run   # then open http://localhost:8080
    ./mvnw test

Collections of recipes (titles with the plural "rețete") are not imported.

Each row has a star to mark it as a favorite, and the table can be filtered to
favorites only. Favorites are stored in the `favorite` column.

Recipes can also be rated from 1 to 5; click the current rating again to clear it.

Search results list favorites, rated recipes and recipes with notes first.

**Remove** takes a recipe off the list. It stays in the database; to bring all
removed recipes back, run `UPDATE recipe SET hidden = FALSE;`.

Clicking a title opens the recipe's own page, where you can write notes. Notes are
stored in the `notes` column and shown in the table.

All recipes are imported on startup when the table is empty. To add recipes
published since then:

    ./mvnw spring-boot:run -Dspring-boot.run.arguments=--recipes.import=true

Links in the text that say "aici" are kept, and so are the addresses of the
photos, which are shown on the recipe page and loaded from the site. To re-read the text of recipes already
stored (favorites, ratings and notes are kept):

    ./mvnw spring-boot:run -Dspring-boot.run.arguments=--recipes.refresh=true

To import from scratch, drop the `recipe` table and restart.
