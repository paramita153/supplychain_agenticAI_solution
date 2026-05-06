package com.example.test.infrastructure.rag;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.example.test.domain.model.DelayCase;

import lombok.extern.slf4j.Slf4j;

/**
 * In-memory vector store implementation for demo purposes
 * Uses simple similarity based on delay hours difference and route matching
 */
@Slf4j
@Component
public class InMemoryVectorStore implements VectorStoreClient {

    private final List<DelayCase> storage = new CopyOnWriteArrayList<>();
    private static final Pattern DELAY_PATTERN = Pattern.compile("(\\d+)\\s*hour", Pattern.CASE_INSENSITIVE);
    private static final Pattern ROUTE_PATTERN = Pattern.compile("([A-Za-z\\s]+)\\s*(?:to|->|→)\\s*([A-Za-z\\s]+)", Pattern.CASE_INSENSITIVE);

    public InMemoryVectorStore() {
        // Initialize with some sample historical cases
        initializeSampleData();
    }

    /**
     * Search for similar delay cases using simple similarity metrics
     * 
     * @param query the search query containing delay hours and route information
     * @param k the number of top results to return (default: 3)
     * @return list of top k similar delay cases
     */
    @Override
    public List<DelayCase> search(String query, int k) {
        if (query == null || query.trim().isEmpty()) {
            log.warn("Empty query received, returning empty list");
            return new ArrayList<>();
        }

        int queryDelayHours = extractDelayHours(query);
        String queryRoute = extractRoute(query);

        log.info("Searching for similar cases - delayHours: {}, route: {}", queryDelayHours, queryRoute);

        // Calculate similarity score for each case
        List<ScoredCase> scoredCases = storage.stream()
                .map(delayCase -> {
                    double score = calculateSimilarity(delayCase, queryDelayHours, queryRoute);
                    return new ScoredCase(delayCase, score);
                })
                .sorted(Comparator.comparingDouble(ScoredCase::score).reversed())
                .limit(Math.min(k, 3)) // Return top k, but max 3 as specified
                .toList();

        List<DelayCase> results = scoredCases.stream()
                .map(ScoredCase::delayCase)
                .toList();

        log.info("Found {} similar cases", results.size());
        return results;
    }

    /**
     * Add a delay case to the vector store
     * 
     * @param delayCase the case to add
     */
    public void add(DelayCase delayCase) {
        if (delayCase != null) {
            storage.add(delayCase);
            log.debug("Added delay case to vector store: {}", delayCase.getRoute());
        }
    }

    /**
     * Clear all stored cases
     */
    public void clear() {
        storage.clear();
        log.info("Cleared vector store");
    }

    /**
     * Calculate similarity score between a case and query
     * Lower delay hour difference = higher score
     * Route match = bonus score
     */
    private double calculateSimilarity(DelayCase delayCase, int queryDelayHours, String queryRoute) {
        double score = 0.0;

        // Similarity based on delay hours (inverse of difference)
        if (delayCase.getDelayHours() != null && queryDelayHours > 0) {
            int delayDiff = Math.abs(delayCase.getDelayHours() - queryDelayHours);
            // Convert difference to similarity score (0-100)
            score += Math.max(0, 100 - delayDiff);
        }

        // Bonus for route matching
        if (delayCase.getRoute() != null && queryRoute != null && !queryRoute.isEmpty()) {
            String caseRoute = delayCase.getRoute().toLowerCase();
            String normalizedQueryRoute = queryRoute.toLowerCase();
            
            if (caseRoute.contains(normalizedQueryRoute) || normalizedQueryRoute.contains(caseRoute)) {
                score += 50; // Route match bonus
            }
        }

        return score;
    }

    /**
     * Extract delay hours from query text
     */
    private int extractDelayHours(String query) {
        Matcher matcher = DELAY_PATTERN.matcher(query);
        if (matcher.find()) {
            try {
                return Integer.parseInt(matcher.group(1));
            } catch (NumberFormatException e) {
                log.warn("Failed to parse delay hours from query");
            }
        }
        return 0;
    }

    /**
     * Extract route information from query text
     */
    private String extractRoute(String query) {
        Matcher matcher = ROUTE_PATTERN.matcher(query);
        if (matcher.find()) {
            String origin = matcher.group(1).trim();
            String destination = matcher.group(2).trim();
            return origin + " -> " + destination;
        }
        return "";
    }

    /**
     * Initialize with sample historical delay cases
     */
    private void initializeSampleData() {
        storage.add(DelayCase.builder()
                .delayHours(12)
                .route("New York -> Los Angeles")
                .issue("Weather conditions causing delays")
                .resolution("Rerouted through southern corridor")
                .build());

        storage.add(DelayCase.builder()
                .delayHours(24)
                .route("Chicago -> Miami")
                .issue("Supplier shortage at origin")
                .resolution("Switched to backup supplier")
                .build());

        storage.add(DelayCase.builder()
                .delayHours(6)
                .route("Seattle -> Portland")
                .issue("Minor traffic congestion")
                .resolution("Monitored and resolved naturally")
                .build());

        storage.add(DelayCase.builder()
                .delayHours(18)
                .route("Boston -> Atlanta")
                .issue("Equipment malfunction")
                .resolution("Rerouted via alternative logistics partner")
                .build());

        storage.add(DelayCase.builder()
                .delayHours(30)
                .route("San Francisco -> Denver")
                .issue("Critical supplier delay")
                .resolution("Emergency supplier switch implemented")
                .build());

        log.info("Initialized vector store with {} sample cases", storage.size());
    }

    /**
     * Helper record for scoring cases
     */
    private record ScoredCase(DelayCase delayCase, double score) {}
}
