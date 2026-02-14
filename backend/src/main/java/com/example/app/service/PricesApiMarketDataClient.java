package com.example.app.service;

import com.example.app.config.CacheConfig;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Fetches market prices from PricesAPI (https://pricesapi.io/).
 * Set PRICESAPI_API_KEY in env or app.restock.pricesapi-api-key in config.
 */
@Component
public class PricesApiMarketDataClient {

    private static final String BASE_URL = "https://api.pricesapi.io/api/v1";
    private static final String COUNTRY = "us";

    /** Category name (lowercase) -> search query for PricesAPI. One search + one offers call per entry. */
    private static final Map<String, String> CATEGORY_TO_SEARCH_QUERY = Map.ofEntries(
            entry("electronics", "electronics"),
            entry("computers", "laptop"),
            entry("laptops", "laptop"),
            entry("cell phones", "smartphone"),
            entry("phones", "smartphone"),
            entry("mobile phones", "smartphone"),
            entry("tv", "television"),
            entry("televisions", "television"),
            entry("tvs", "television"),
            entry("cameras", "camera"),
            entry("video games", "video game"),
            entry("gaming", "gaming console"),
            entry("headphones", "headphones"),
            entry("audio", "speakers"),
            entry("tablets", "tablet"),
            entry("smart home", "smart home"),
            entry("appliances", "appliances"),
            entry("kitchen appliances", "kitchen appliance")
    );

    private static Map.Entry<String, String> entry(String k, String v) {
        return new AbstractMap.SimpleEntry<>(k, v);
    }

    private final RestTemplate restTemplate;
    private final String apiKey;

    public PricesApiMarketDataClient(RestTemplate restTemplate,
                                    @Value("${app.restock.pricesapi-api-key:}") String apiKey) {
        this.restTemplate = restTemplate;
        this.apiKey = apiKey != null ? apiKey.trim() : "";
    }

    /**
     * Returns category name (our app's naming) -> average market price from PricesAPI.
     * Cached for 1 hour; retries and circuit breaker on failure.
     */
    @Cacheable(CacheConfig.MARKET_PRICES_CACHE)
    @Retry(name = "pricesapi")
    @CircuitBreaker(name = "pricesapi", fallbackMethod = "fetchMarketPricesFallback")
    public Map<String, BigDecimal> fetchMarketPricesByCategory() {
        if (apiKey.isBlank()) return Map.of();
        Map<String, BigDecimal> result = new HashMap<>();
        HttpHeaders headers = new HttpHeaders();
        headers.set("x-api-key", apiKey);

        for (Map.Entry<String, String> e : CATEGORY_TO_SEARCH_QUERY.entrySet()) {
            String categoryName = e.getKey();
            String query = e.getValue();
            String productId = searchFirstProductId(query, headers);
            if (productId == null) continue;
            BigDecimal avgPrice = fetchAverageOfferPrice(productId, headers);
            if (avgPrice != null && avgPrice.compareTo(BigDecimal.ZERO) > 0) {
                result.put(categoryName, avgPrice);
            }
        }

        return result;
    }

    @SuppressWarnings("unused")
    public Map<String, BigDecimal> fetchMarketPricesFallback(Exception ex) {
        return Map.of();
    }

    /**
     * Fetches average market price for a specific product by searching PricesAPI by product name.
     * Returns what other sellers list for this product (same/similar item), not category average.
     * No caching here; caller stores in DB.
     */
    public BigDecimal fetchMarketPriceForProduct(String productName) {
        if (apiKey.isBlank() || productName == null || productName.isBlank()) return null;
        HttpHeaders headers = new HttpHeaders();
        headers.set("x-api-key", apiKey);
        String productId = searchFirstProductId(productName.trim(), headers);
        if (productId == null) return null;
        return fetchAverageOfferPrice(productId, headers);
    }

    private String searchFirstProductId(String query, HttpHeaders headers) {
        String url = UriComponentsBuilder.fromHttpUrl(BASE_URL + "/products/search")
                .queryParam("q", query)
                .queryParam("limit", 1)
                .queryParam("country", COUNTRY)
                .build()
                .toUriString();
        try {
            ResponseEntity<PricesApiSearchResponse> resp = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    new HttpEntity<>(headers),
                    PricesApiSearchResponse.class
            );
            if (resp.getBody() == null || !Boolean.TRUE.equals(resp.getBody().success)) return null;
            PricesApiSearchData data = resp.getBody().data;
            if (data == null || data.results == null || data.results.isEmpty()) return null;
            return data.results.get(0).id;
        } catch (Exception e) {
            return null;
        }
    }

    private BigDecimal fetchAverageOfferPrice(String productId, HttpHeaders headers) {
        String url = UriComponentsBuilder.fromHttpUrl(BASE_URL + "/products/" + productId + "/offers")
                .queryParam("country", COUNTRY)
                .build()
                .toUriString();
        try {
            ResponseEntity<PricesApiOffersResponse> resp = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    new HttpEntity<>(headers),
                    PricesApiOffersResponse.class
            );
            if (resp.getBody() == null || !Boolean.TRUE.equals(resp.getBody().success)) return null;
            List<PricesApiOffer> offers = resp.getBody().data != null ? resp.getBody().data.offers : null;
            if (offers == null || offers.isEmpty()) return null;
            double avg = offers.stream()
                    .mapToDouble(o -> o.price != null ? o.price : 0)
                    .filter(v -> v > 0)
                    .average()
                    .orElse(0);
            if (avg <= 0) return null;
            return BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP);
        } catch (Exception e) {
            return null;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class PricesApiSearchResponse {
        @JsonProperty("success")
        public Boolean success;
        @JsonProperty("data")
        public PricesApiSearchData data;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class PricesApiSearchData {
        @JsonProperty("results")
        public List<PricesApiSearchResult> results;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class PricesApiSearchResult {
        @JsonProperty("id")
        public String id;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class PricesApiOffersResponse {
        @JsonProperty("success")
        public Boolean success;
        @JsonProperty("data")
        public PricesApiOffersData data;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class PricesApiOffersData {
        @JsonProperty("offers")
        public List<PricesApiOffer> offers;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class PricesApiOffer {
        @JsonProperty("price")
        public Double price;
    }
}
