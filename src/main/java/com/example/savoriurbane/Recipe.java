package com.example.savoriurbane;

import java.util.List;

/** One row of the {@code recipe} table. {@code ingredients} holds one ingredient per line. */
public record Recipe(Long id, String title, String ingredients, String description, String sourceUrl,
        boolean favorite, Integer rating, String notes) {

    public List<String> ingredientList() {
        return ingredients.lines().toList();
    }

    public List<Paragraph> paragraphs() {
        return description.lines()
                .filter(line -> !line.isBlank())
                .map(line -> new Paragraph(line, isHeading(line)))
                .toList();
    }

    /** The stored text has no markup, so a short line that does not end a sentence is taken as a heading. */
    private static boolean isHeading(String line) {
        return line.length() <= 120 && ".!:,;)".indexOf(line.charAt(line.length() - 1)) < 0;
    }

    public record Paragraph(String text, boolean heading) {
    }
}
