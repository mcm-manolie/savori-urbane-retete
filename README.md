# savori-urbane

A Spring Boot web app that stores recipes from the
[savoriurbane.com A-Z list](https://savoriurbane.com/lista-retete-de-la-a-la-z/)
in a local H2 database and shows the table on its home page.

Requires Java 21 and PostgreSQL. Maven is provided by the wrapper.

    brew install postgresql@18
    brew services start postgresql@18
    $(brew --prefix postgresql@18)/bin/createdb savori_urbane

    ./mvnw spring-boot:run   # then open http://localhost:8080
    ./mvnw test

Collections of recipes (titles with the plural "rețete") are not imported.

On startup the app imports recipes until it holds `recipes.import-limit` of them
(see `application.properties`). To import from
scratch, drop the `recipe` table and restart.
