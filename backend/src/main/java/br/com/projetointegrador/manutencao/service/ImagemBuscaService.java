package br.com.projetointegrador.manutencao.service;

import br.com.projetointegrador.manutencao.dto.ImagemBuscaResponse;
import br.com.projetointegrador.manutencao.dto.ImagemResponse;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.HtmlUtils;

import java.net.URI;
import java.text.Normalizer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Service
public class ImagemBuscaService {
    private static final Logger log = LoggerFactory.getLogger(ImagemBuscaService.class);
    private static final String ALLOWED_LICENSES = "by,by-sa,cc0,pdm";
    private static final Duration SUCCESS_CACHE_TTL = Duration.ofHours(24);
    private static final Duration EMPTY_CACHE_TTL = Duration.ofMinutes(10);
    private static final Duration FAILURE_CACHE_TTL = Duration.ofMinutes(1);
    private static final int MAX_CACHE_ENTRIES = 256;
    private static final Map<String, List<String>> MODEL_ALIASES = Map.of(
            "samsung|xe310xba", List.of("Samsung Chromebook 4", "Chromebook 4 XE310XBA")
    );
    private static final Map<String, Set<String>> MANUFACTURER_DOMAINS = Map.ofEntries(
            Map.entry("acer", Set.of("acer.com")),
            Map.entry("apple", Set.of("apple.com")),
            Map.entry("asus", Set.of("asus.com")),
            Map.entry("dell", Set.of("dell.com")),
            Map.entry("hewlett packard", Set.of("hp.com")),
            Map.entry("hp", Set.of("hp.com")),
            Map.entry("lenovo", Set.of("lenovo.com")),
            Map.entry("lg", Set.of("lg.com")),
            Map.entry("microsoft", Set.of("microsoft.com")),
            Map.entry("msi", Set.of("msi.com")),
            Map.entry("samsung", Set.of("samsung.com"))
    );

    private final RestClient openverseRestClient;
    private final RestClient wikimediaRestClient;
    private final Executor searchExecutor;
    private final Map<String, CachedSearch> cache = new LinkedHashMap<>(16, 0.75f, true);

    public ImagemBuscaService(
            @Qualifier("openverseRestClient") RestClient openverseRestClient,
            @Qualifier("wikimediaRestClient") RestClient wikimediaRestClient,
            @Qualifier("imageSearchExecutor") Executor searchExecutor) {
        this.openverseRestClient = openverseRestClient;
        this.wikimediaRestClient = wikimediaRestClient;
        this.searchExecutor = searchExecutor;
    }

    public ImagemBuscaResponse pesquisar(String marca, String modelo) {
        return pesquisar(marca, modelo, false);
    }

    public ImagemBuscaResponse pesquisar(String marca, String modelo, boolean atualizar) {
        String normalizedBrand = normalize(marca);
        String normalizedModel = normalize(modelo);
        if (normalizedBrand.isBlank() || normalizedModel.isBlank()) {
            return new ImagemBuscaResponse(List.of(), true, "Informe a marca e o modelo para pesquisar.");
        }

        String key = normalizedBrand + "|" + normalizedModel;
        if (atualizar) {
            synchronized (cache) {
                cache.remove(key);
            }
        } else {
            CachedSearch cached = cachedSearch(key);
            if (cached != null) return cached.response();
        }

        List<String> queries = queryVariants(marca, modelo);
        boolean available = false;
        Map<String, Candidate> candidatesByUrl = new LinkedHashMap<>();
        for (String query : queries) {
            CompletableFuture<ProviderSearch> openverse = CompletableFuture.supplyAsync(
                    () -> searchOpenverse(query, marca, modelo), searchExecutor);
            CompletableFuture<ProviderSearch> wikimedia = CompletableFuture.supplyAsync(
                    () -> searchWikimedia(query, marca, modelo), searchExecutor);
            ProviderSearch openverseResult = openverse.join();
            ProviderSearch wikimediaResult = wikimedia.join();
            available |= openverseResult.available() || wikimediaResult.available();
            for (Candidate candidate : openverseResult.results()) {
                candidatesByUrl.merge(
                        canonicalUrl(candidate.image().url()),
                        candidate,
                        this::preferCandidate);
            }
            for (Candidate candidate : wikimediaResult.results()) {
                candidatesByUrl.merge(
                        canonicalUrl(candidate.image().url()),
                        candidate,
                        this::preferCandidate);
            }
            if (!candidatesByUrl.isEmpty()) break;
        }

        List<ImagemResponse> images = candidatesByUrl.values().stream()
                .sorted(Comparator.comparing((Candidate candidate) -> candidate.image().officialSource()).reversed()
                        .thenComparing(Candidate::relevance, Comparator.reverseOrder())
                        .thenComparing(candidate -> hasOptimizedThumbnail(candidate.image()), Comparator.reverseOrder()))
                .limit(12)
                .map(Candidate::image)
                .toList();
        String message = !available
                ? "As fontes de imagens estão indisponíveis. O cadastro pode continuar sem imagem."
                : images.isEmpty()
                    ? "Nenhuma imagem licenciada com correspondência suficiente foi encontrada."
                    : "";
        ImagemBuscaResponse response = new ImagemBuscaResponse(images, available, message);
        Duration ttl = !available ? FAILURE_CACHE_TTL : images.isEmpty() ? EMPTY_CACHE_TTL : SUCCESS_CACHE_TTL;
        putCache(key, new CachedSearch(response, System.nanoTime() + ttl.toNanos()));
        return response;
    }

    public Optional<ImagemResponse> selecionar(String id, String marca, String modelo) {
        if (id == null || id.isBlank()) return Optional.empty();
        String key = normalize(marca) + "|" + normalize(modelo);
        long now = System.nanoTime();
        synchronized (cache) {
            cache.entrySet().removeIf(entry -> entry.getValue().expiresAt() <= now);
            CachedSearch search = cache.get(key);
            if (search == null) return Optional.empty();
            return search.response().results().stream()
                    .filter(image -> image.id().equals(id))
                    .findFirst();
        }
    }

    private ProviderSearch searchOpenverse(String query, String marca, String modelo) {
        try {
            JsonNode payload = openverseRestClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/v1/images/")
                            .queryParam("q", query)
                            .queryParam("license", ALLOWED_LICENSES)
                            .queryParam("page_size", 20)
                            .queryParam("mature", false)
                            .build())
                    .retrieve()
                    .body(JsonNode.class);
            return new ProviderSearch(parseOpenverseResults(payload, marca, modelo), true);
        } catch (RestClientException exception) {
            log.warn("Openverse image search failed for query '{}': {}", query, exception.getMessage());
            return new ProviderSearch(List.of(), false);
        }
    }

    private ProviderSearch searchWikimedia(String query, String marca, String modelo) {
        try {
            JsonNode payload = wikimediaRestClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/w/api.php")
                            .queryParam("action", "query")
                            .queryParam("generator", "search")
                            .queryParam("gsrsearch", query)
                            .queryParam("gsrnamespace", 6)
                            .queryParam("gsrlimit", 12)
                            .queryParam("prop", "imageinfo")
                            .queryParam("iiprop", "url|extmetadata|mime")
                            .queryParam("iiurlwidth", 320)
                            .queryParam("inprop", "url")
                            .queryParam("format", "json")
                            .build())
                    .retrieve()
                    .body(JsonNode.class);
            return new ProviderSearch(parseWikimediaResults(payload, marca, modelo), true);
        } catch (RestClientException exception) {
            log.warn("Wikimedia Commons image search failed for query '{}': {}", query, exception.getMessage());
            return new ProviderSearch(List.of(), false);
        }
    }

    private List<Candidate> parseOpenverseResults(JsonNode payload, String marca, String modelo) {
        JsonNode results = payload == null ? null : payload.path("results");
        if (results == null || !results.isArray()) return List.of();
        List<Candidate> candidates = new ArrayList<>();
        for (JsonNode result : results) {
            String id = text(result, "id");
            String url = httpsUrl(text(result, "url"));
            String sourceUrl = httpsUrl(text(result, "foreign_landing_url"));
            String license = text(result, "license");
            if (id.isBlank() || url == null || sourceUrl == null || !isAllowedLicense(license)) continue;
            String title = text(result, "title");
            String description = stripHtml(text(result, "description"));
            int relevance = relevance(marca, modelo, title, description);
            if (relevance < 0) continue;

            String thumbnailUrl = httpsUrl(text(result, "thumbnail"));
            String creatorUrl = httpsUrl(text(result, "creator_url"));
            String licenseUrl = httpsUrl(text(result, "license_url"));
            String creator = stripHtml(text(result, "creator"));
            String attribution = stripHtml(text(result, "attribution"));
            String source = text(result, "source");
            boolean official = isOfficialSource(marca, url, sourceUrl);
            ImagemResponse image = new ImagemResponse(
                    "openverse-" + id,
                    url,
                    thumbnailUrl == null ? url : thumbnailUrl,
                    sourceUrl,
                    title,
                    creator,
                    creatorUrl,
                    license,
                    text(result, "license_version"),
                    licenseUrl,
                    attribution,
                    source,
                    official);
            candidates.add(new Candidate(image, relevance));
        }
        return candidates;
    }

    private List<Candidate> parseWikimediaResults(JsonNode payload, String marca, String modelo) {
        JsonNode pages = payload == null ? null : payload.path("query").path("pages");
        if (pages == null || !pages.isObject()) return List.of();
        List<Candidate> candidates = new ArrayList<>();
        for (JsonNode page : pages) {
            JsonNode imageInfo = page.path("imageinfo").path(0);
            JsonNode metadata = imageInfo.path("extmetadata");
            String mime = text(imageInfo, "mime");
            String url = httpsUrl(text(imageInfo, "url"));
            String thumbnailUrl = httpsUrl(text(imageInfo, "thumburl"));
            String sourceUrl = httpsUrl(text(imageInfo, "descriptionurl"));
            String license = metadataValue(metadata, "LicenseShortName");
            String licenseUrl = httpsUrl(metadataValue(metadata, "LicenseUrl"));
            String title = firstNonBlank(
                    stripHtml(metadataValue(metadata, "ObjectName")),
                    page.path("title").asText("").replaceFirst("^File:", "").replace('_', ' '));
            String description = stripHtml(metadataValue(metadata, "ImageDescription"));
            int relevance = relevance(marca, modelo, title, description);
            if (!mime.startsWith("image/") || url == null || thumbnailUrl == null || sourceUrl == null
                    || !isAllowedWikimediaLicense(license) || relevance < 0) {
                continue;
            }

            String creator = stripHtml(metadataValue(metadata, "Artist"));
            String attribution = stripHtml(metadataValue(metadata, "Attribution"));
            if (attribution.isBlank()) attribution = firstNonBlank(metadataValue(metadata, "Credit"), creator);
            ImagemResponse image = new ImagemResponse(
                    "wikimedia-" + page.path("pageid").asText(),
                    url,
                    thumbnailUrl,
                    sourceUrl,
                    title,
                    creator,
                    null,
                    license,
                    "",
                    licenseUrl,
                    attribution,
                    "Wikimedia Commons",
                    isOfficialSource(marca, url, sourceUrl));
            candidates.add(new Candidate(image, relevance));
        }
        return candidates;
    }

    private List<String> queryVariants(String marca, String modelo) {
        LinkedHashSet<String> queries = new LinkedHashSet<>();
        String brand = marca.trim();
        String model = modelo.trim();
        addQuery(queries, brand + " " + model);
        addQuery(queries, model);
        String spacedModel = model.replaceAll("[-_/]+", " ").replaceAll("\\s+", " ").trim();
        if (!spacedModel.equalsIgnoreCase(model)) addQuery(queries, brand + " " + spacedModel);
        for (String alias : MODEL_ALIASES.getOrDefault(normalize(brand) + "|" + normalize(model), List.of())) {
            addQuery(queries, alias);
        }
        return List.copyOf(queries);
    }

    private void addQuery(Set<String> queries, String value) {
        if (!value.isBlank() && queries.size() < 3) queries.add(value.trim());
    }

    private int relevance(String brand, String model, String title, String description) {
        String normalizedTitle = normalizeSearchText(title);
        Set<String> titleWords = words(normalizedTitle);
        boolean brandMatch = titleWords.containsAll(words(normalizeSearchText(brand)));
        String normalizedDescription = normalizeSearchText(description);
        int bestScore = -1;
        for (String modelName : acceptedModelNames(brand, model)) {
            String normalizedModel = normalizeSearchText(modelName);
            Set<String> modelWords = words(normalizedModel);
            if (modelWords.isEmpty()) continue;
            boolean fullModelMatch = containsPhrase(normalizedTitle, normalizedModel);
            if (!fullModelMatch) continue;
            boolean exactLongModelCode = modelWords.size() == 1
                    && normalizedModel.length() >= 6
                    && titleWords.contains(normalizedModel);
            if (!brandMatch && !exactLongModelCode) continue;
            int descriptionBonus = normalizedDescription.contains(normalizedModel) ? 5 : 0;
            bestScore = Math.max(bestScore, (fullModelMatch ? 100 : 80) + (brandMatch ? 10 : 0) + descriptionBonus);
        }
        return bestScore;
    }

    private boolean containsPhrase(String text, String phrase) {
        return (" " + text + " ").contains(" " + phrase + " ");
    }

    private Candidate preferCandidate(Candidate current, Candidate incoming) {
        Comparator<Candidate> preference = Comparator
                .comparing((Candidate candidate) -> candidate.image().officialSource())
                .thenComparing(candidate -> hasOptimizedThumbnail(candidate.image()))
                .thenComparing(candidate -> "Wikimedia Commons".equals(candidate.image().source()))
                .thenComparing(Candidate::relevance);
        return preference.compare(incoming, current) > 0 ? incoming : current;
    }

    private List<String> acceptedModelNames(String brand, String model) {
        List<String> names = new ArrayList<>();
        names.add(model);
        names.addAll(MODEL_ALIASES.getOrDefault(normalize(brand) + "|" + normalize(model), List.of()));
        return names;
    }

    private Set<String> words(String value) {
        if (value.isBlank()) return Set.of();
        return new HashSet<>(List.of(value.split(" ")));
    }

    private String normalizeSearchText(String value) {
        if (value == null) return "";
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", " ")
                .trim()
                .replaceAll("\\s+", " ");
    }

    private String metadataValue(JsonNode metadata, String field) {
        return text(metadata.path(field), "value");
    }

    private String stripHtml(String value) {
        if (value == null || value.isBlank()) return "";
        return HtmlUtils.htmlUnescape(value.replaceAll("(?s)<[^>]*>", " "))
                .replaceAll("\\s+", " ")
                .trim();
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) return value;
        }
        return "";
    }

    private String canonicalUrl(String value) {
        try {
            URI uri = URI.create(value);
            return uri.getScheme().toLowerCase(Locale.ROOT) + "://"
                    + uri.getHost().toLowerCase(Locale.ROOT) + uri.getPath();
        } catch (IllegalArgumentException exception) {
            return value;
        }
    }

    private boolean hasOptimizedThumbnail(ImagemResponse image) {
        return !image.thumbnailUrl().equals(image.url());
    }

    private boolean isOfficialSource(String brand, String imageUrl, String sourceUrl) {
        String normalizedBrand = normalize(brand).replace('-', ' ');
        Set<String> domains = MANUFACTURER_DOMAINS.get(normalizedBrand);
        if (domains == null) {
            domains = MANUFACTURER_DOMAINS.entrySet().stream()
                    .filter(entry -> normalizedBrand.startsWith(entry.getKey() + " "))
                    .map(Map.Entry::getValue)
                    .findFirst()
                    .orElse(null);
        }
        if (domains == null) return false;
        return domains.stream().anyMatch(domain -> belongsToDomain(imageUrl, domain) || belongsToDomain(sourceUrl, domain));
    }

    private boolean belongsToDomain(String url, String domain) {
        try {
            String host = URI.create(url).getHost();
            return host != null && (host.equalsIgnoreCase(domain) || host.toLowerCase(Locale.ROOT).endsWith("." + domain));
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private boolean isAllowedLicense(String license) {
        return Set.of("by", "by-sa", "cc0", "pdm").contains(license.toLowerCase(Locale.ROOT));
    }

    private boolean isAllowedWikimediaLicense(String license) {
        String normalizedLicense = license == null ? "" : license.trim().toLowerCase(Locale.ROOT);
        return normalizedLicense.startsWith("cc by ")
                || normalizedLicense.startsWith("cc by-sa ")
                || normalizedLicense.equals("cc0")
                || normalizedLicense.startsWith("cc0 ")
                || normalizedLicense.equals("public domain")
                || normalizedLicense.equals("public domain mark");
    }

    private String httpsUrl(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            URI uri = URI.create(value);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null ? value : null;
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? "" : value.asText("");
    }

    private String normalize(String value) {
        if (value == null) return "";
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .trim()
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }

    private CachedSearch cachedSearch(String key) {
        long now = System.nanoTime();
        synchronized (cache) {
            CachedSearch entry = cache.get(key);
            if (entry == null) return null;
            if (entry.expiresAt() <= now) {
                cache.remove(key);
                return null;
            }
            return entry;
        }
    }

    private void putCache(String key, CachedSearch entry) {
        synchronized (cache) {
            cache.put(key, entry);
            while (cache.size() > MAX_CACHE_ENTRIES) {
                cache.remove(cache.keySet().iterator().next());
            }
        }
    }

    private record Candidate(ImagemResponse image, int relevance) {}
    private record CachedSearch(ImagemBuscaResponse response, long expiresAt) {}
    private record ProviderSearch(List<Candidate> results, boolean available) {}
}
