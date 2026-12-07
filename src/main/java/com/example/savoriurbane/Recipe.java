package com.example.savoriurbane;

import java.util.ArrayList;
import java.util.List;

/** One row of the {@code recipe} table. {@code ingredients} holds one ingredient per line. */
public record Recipe(Long id, String title, String ingredients, String description, String sourceUrl,
        boolean favorite, Integer rating, String notes,
        String descriptionLinks) {

    public List<String> ingredientList() {
        return ingredients.lines().toList();
    }

    /** The description line by line, each split into plain text and links. */
    public List<Paragraph> paragraphs() {
        List<Link> links = descriptionLinks == null ? List.of() : descriptionLinks.lines().map(Link::parse).toList();
        List<Paragraph> paragraphs = new ArrayList<>();
        int start = 0;
        for (String line : description.split("\n", -1)) {
            if (!line.isBlank()) {
                paragraphs.add(new Paragraph(segments(line, start, links), isHeading(line)));
            }
            start += line.length() + 1;
        }
        return paragraphs;
    }

    private static List<Segment> segments(String line, int lineStart, List<Link> links) {
        List<Segment> segments = new ArrayList<>();
        int done = 0;
        for (Link link : links) {
            int from = link.start() - lineStart;
            int to = link.end() - lineStart;
            if (from >= done && to <= line.length()) {
                if (from > done) {
                    segments.add(new Segment(line.substring(done, from), null));
                }
                segments.add(new Segment(line.substring(from, to), link.url()));
                done = to;
            }
        }
        if (done < line.length()) {
            segments.add(new Segment(line.substring(done), null));
        }
        return segments;
    }

    /** The stored text has no markup, so a short line that does not end a sentence is taken as a heading. */
    private static boolean isHeading(String line) {
        return line.length() <= 120 && ".!:,;)".indexOf(line.charAt(line.length() - 1)) < 0;
    }

    /** A link covering the characters from {@code start} to {@code end} of the description. */
    public record Link(int start, int end, String url) {

        static Link parse(String line) {
            String[] parts = line.split(" ", 3);
            return new Link(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), parts[2]);
        }

        String format() {
            return start + " " + end + " " + url;
        }
    }

    public record Paragraph(List<Segment> segments, boolean heading) {
    }

    /** {@code url} is null for plain text. */
    public record Segment(String text, String url) {
    }
}
