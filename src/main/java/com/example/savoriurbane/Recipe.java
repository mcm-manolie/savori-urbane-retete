package com.example.savoriurbane;

/** One card on the home page. {@code imageUrl} is null when the post has no photo. */
public record Recipe(String title, String excerpt, String url, String imageUrl) {
}
