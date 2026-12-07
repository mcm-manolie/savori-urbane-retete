# savori-urbane

A Spring Boot web app whose home page lists the 100 newest recipes from
[savoriurbane.com](https://savoriurbane.com), each linking to the original.

Requires Java 21. Maven is provided by the wrapper.

    ./mvnw spring-boot:run   # then open http://localhost:8080
    ./mvnw test

The list is read from the site's WordPress REST API and cached for one hour.
