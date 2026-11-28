package com.aitestpro.backend.service.learn;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Fetches real, playable YouTube videos (search + oEmbed title validation). No fabricated content.
 */
@Component
public class YouTubeLearnSource {

    private static final Logger log = LoggerFactory.getLogger(YouTubeLearnSource.class);
    private static final Pattern VIDEO_ID = Pattern.compile("\"videoId\":\"([a-zA-Z0-9_-]{11})\"");
    private static final String[] QUERIES = {
            "software testing tutorial for beginners",
            "manual testing STLC SDLC",
            "ISTQB foundation level tutorial",
            "how to write test cases software testing",
            "bug life cycle software testing",
            "regression testing tutorial",
            "agile testing tutorial QA",
            "selenium webdriver tutorial for beginners",
            "API testing tutorial beginners",
            "software testing interview questions"
    };

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(12))
            .build();
    private int queryIndex;

    public YouTubeLearnSource(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public List<DiscoveredVideo> searchUnique(int desired, java.util.Set<String> alreadyHave) {
        List<DiscoveredVideo> out = new ArrayList<>();
        if (desired <= 0) {
            return out;
        }
        int attempts = 0;
        while (out.size() < desired && attempts < QUERIES.length * 2) {
            String query = QUERIES[queryIndex % QUERIES.length];
            queryIndex++;
            attempts++;
            for (String videoId : searchVideoIds(query)) {
                if (alreadyHave.contains(videoId)) {
                    continue;
                }
                if (out.stream().anyMatch(v -> v.videoId().equals(videoId))) {
                    continue;
                }
                String title = resolveTitle(videoId);
                if (title == null || title.isBlank()) {
                    continue; // skip broken / unplayable
                }
                out.add(new DiscoveredVideo(
                        videoId,
                        title,
                        "Software testing video from YouTube: " + title,
                        "library",
                        "More Software Testing Videos",
                        "YOUTUBE_SEARCH"
                ));
                if (out.size() >= desired) {
                    break;
                }
            }
        }
        return out;
    }

    private List<String> searchVideoIds(String query) {
        try {
            String body = """
                    {"context":{"client":{"clientName":"WEB","clientVersion":"2.20241126.01.00"}},"query":%s}
                    """.formatted(objectMapper.writeValueAsString(query));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://www.youtube.com/youtubei/v1/search?prettyPrint=false"))
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("YouTube search HTTP {}", response.statusCode());
                return List.of();
            }
            Map<String, Boolean> unique = new LinkedHashMap<>();
            Matcher m = VIDEO_ID.matcher(response.body());
            while (m.find()) {
                unique.putIfAbsent(m.group(1), Boolean.TRUE);
            }
            return new ArrayList<>(unique.keySet());
        } catch (Exception ex) {
            log.warn("YouTube search failed: {}", ex.getMessage());
            return List.of();
        }
    }

    public String resolveTitle(String videoId) {
        try {
            String url = "https://www.youtube.com/oembed?url="
                    + URLEncoder.encode("https://www.youtube.com/watch?v=" + videoId, StandardCharsets.UTF_8)
                    + "&format=json";
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return null;
            }
            JsonNode node = objectMapper.readTree(response.body());
            String title = node.path("title").asText(null);
            return title == null || title.isBlank() ? null : title.trim();
        } catch (Exception ex) {
            return null;
        }
    }

    public record DiscoveredVideo(
            String videoId,
            String title,
            String description,
            String sectionKey,
            String sectionTitle,
            String source
    ) {
    }
}
