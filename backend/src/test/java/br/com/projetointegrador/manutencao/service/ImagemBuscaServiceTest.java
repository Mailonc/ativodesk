package br.com.projetointegrador.manutencao.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ImagemBuscaServiceTest {
    @Test
    void searchesOpenverseAndCommonsAndCachesTheLicensedExactCandidates() {
        RestClient.Builder openverseBuilder = RestClient.builder().baseUrl("https://api.openverse.org");
        MockRestServiceServer openverse = MockRestServiceServer.bindTo(openverseBuilder).build();
        RestClient.Builder commonsBuilder = RestClient.builder().baseUrl("https://commons.wikimedia.org");
        MockRestServiceServer commons = MockRestServiceServer.bindTo(commonsBuilder).build();

        openverse.expect(request -> assertQuery(request.getURI().getRawQuery(), "q=Dell XPS 13"))
                .andRespond(withSuccess(openverseDellResult(), MediaType.APPLICATION_JSON));
        commons.expect(request -> assertQuery(request.getURI().getRawQuery(), "gsrsearch=Dell XPS 13"))
                .andRespond(withSuccess(commonsDellResult(), MediaType.APPLICATION_JSON));

        ImagemBuscaService service = service(openverseBuilder, commonsBuilder);
        var first = service.pesquisar("Dell", "XPS 13");
        var cached = service.pesquisar(" dell ", "xps   13");

        assertTrue(first.available());
        assertEquals(2, first.results().size());
        assertTrue(first.results().getFirst().officialSource());
        assertEquals("Wikimedia Commons", first.results().getLast().source());
        assertTrue(first.results().getLast().thumbnailUrl().contains("/320px-"));
        assertTrue(service.selecionar(first.results().getFirst().id(), "Dell", "XPS 13").isPresent());
        assertEquals(first, cached);
        openverse.verify();
        commons.verify();
    }

    @Test
    void excludesBroadResultsThatDoNotNameTheRequestedModel() {
        RestClient.Builder openverseBuilder = RestClient.builder().baseUrl("https://api.openverse.org");
        MockRestServiceServer openverse = MockRestServiceServer.bindTo(openverseBuilder).build();
        RestClient.Builder commonsBuilder = RestClient.builder().baseUrl("https://commons.wikimedia.org");
        MockRestServiceServer commons = MockRestServiceServer.bindTo(commonsBuilder).build();

        String results = """
                {"results":[
                  {"id":"exact","url":"https://images.acer.com/aspire-5.jpg",
                   "thumbnail":"https://images.acer.com/aspire-5-small.jpg",
                   "foreign_landing_url":"https://www.acer.com/aspire-5",
                   "title":"Acer Aspire 5","creator":"Acer","license":"by","source":"flickr"},
                  {"id":"wrong-variant","url":"https://images.acer.com/a515-51.jpg",
                   "thumbnail":"https://images.acer.com/a515-51-small.jpg",
                   "foreign_landing_url":"https://www.acer.com/a515-51",
                   "title":"Acer Aspire A515-51","description":"Acer Aspire 5","creator":"Acer","license":"by","source":"flickr"},
                  {"id":"wrong-series","url":"https://images.acer.com/aspire-one.jpg",
                   "thumbnail":"https://images.acer.com/aspire-one-small.jpg",
                   "foreign_landing_url":"https://www.acer.com/aspire-one",
                   "title":"Acer Aspire One Unboxing 5","creator":"Acer","license":"by","source":"flickr"}
                ]}
                """;
        openverse.expect(request -> assertQuery(request.getURI().getRawQuery(), "q=Acer Aspire 5"))
                .andRespond(withSuccess(results, MediaType.APPLICATION_JSON));
        commons.expect(request -> assertQuery(request.getURI().getRawQuery(), "gsrsearch=Acer Aspire 5"))
                .andRespond(withSuccess(commonsRestrictedAcerResult(), MediaType.APPLICATION_JSON));

        var response = service(openverseBuilder, commonsBuilder).pesquisar("Acer", "Aspire 5");

        assertEquals(1, response.results().size());
        assertEquals("openverse-exact", response.results().getFirst().id());
        openverse.verify();
        commons.verify();
    }

    @Test
    void refreshBypassesCachedNoResultAndSearchesModelAlias() {
        RestClient.Builder openverseBuilder = RestClient.builder().baseUrl("https://api.openverse.org");
        MockRestServiceServer openverse = MockRestServiceServer.bindTo(openverseBuilder).build();
        RestClient.Builder commonsBuilder = RestClient.builder().baseUrl("https://commons.wikimedia.org");
        MockRestServiceServer commons = MockRestServiceServer.bindTo(commonsBuilder).build();

        for (int attempt = 0; attempt < 2; attempt++) {
            String aliasResult = attempt == 0 ? "{\"results\":[]}" : """
                    {"results":[{"id":"chromebook-4","url":"https://images.example.org/chromebook-4.jpg",
                      "thumbnail":"https://images.example.org/chromebook-4-small.jpg",
                      "foreign_landing_url":"https://example.org/chromebook-4",
                      "title":"Samsung Chromebook 4","creator":"Samsung","license":"by",
                      "source":"flickr"}]}
                    """;
            openverse.expect(request -> assertQuery(request.getURI().getRawQuery(), "q=Samsung XE310XBA"))
                    .andRespond(withSuccess("{\"results\":[]}", MediaType.APPLICATION_JSON));
            openverse.expect(request -> assertQuery(request.getURI().getRawQuery(), "q=XE310XBA"))
                    .andRespond(withSuccess("{\"results\":[]}", MediaType.APPLICATION_JSON));
            openverse.expect(request -> assertQuery(request.getURI().getRawQuery(), "q=Samsung Chromebook 4"))
                    .andRespond(withSuccess(aliasResult, MediaType.APPLICATION_JSON));
        }
        for (int attempt = 0; attempt < 2; attempt++) {
            commons.expect(request -> assertQuery(request.getURI().getRawQuery(), "gsrsearch=Samsung XE310XBA"))
                    .andRespond(withSuccess("{\"query\":{\"pages\":{}}}", MediaType.APPLICATION_JSON));
            commons.expect(request -> assertQuery(request.getURI().getRawQuery(), "gsrsearch=XE310XBA"))
                    .andRespond(withSuccess("{\"query\":{\"pages\":{}}}", MediaType.APPLICATION_JSON));
            commons.expect(request -> assertQuery(request.getURI().getRawQuery(), "gsrsearch=Samsung Chromebook 4"))
                    .andRespond(withSuccess("{\"query\":{\"pages\":{}}}", MediaType.APPLICATION_JSON));
        }

        var service = service(openverseBuilder, commonsBuilder);
        var first = service.pesquisar("Samsung", "XE310XBA");
        var refreshed = service.pesquisar("Samsung", "XE310XBA", true);

        assertTrue(first.results().isEmpty());
        assertEquals(1, refreshed.results().size());
        assertEquals("Samsung Chromebook 4", refreshed.results().getFirst().title());
        assertTrue(service.selecionar(refreshed.results().getFirst().id(), "Samsung", "XE310XBA").isPresent());
        openverse.verify();
        commons.verify();
    }

    @Test
    void reportsProviderOutageWithoutBlockingTheComputerRegistration() {
        RestClient.Builder openverseBuilder = RestClient.builder().baseUrl("https://api.openverse.org");
        MockRestServiceServer openverse = MockRestServiceServer.bindTo(openverseBuilder).build();
        RestClient.Builder commonsBuilder = RestClient.builder().baseUrl("https://commons.wikimedia.org");
        MockRestServiceServer commons = MockRestServiceServer.bindTo(commonsBuilder).build();
        openverse.expect(times(2), requestTo(org.hamcrest.Matchers.containsString("/v1/images/")))
                .andRespond(withServerError());
        commons.expect(times(2), requestTo(org.hamcrest.Matchers.containsString("/w/api.php")))
                .andRespond(withServerError());

        var response = service(openverseBuilder, commonsBuilder).pesquisar("HP", "EliteBook");

        assertFalse(response.available());
        assertTrue(response.results().isEmpty());
        assertTrue(response.message().contains("cadastro pode continuar"));
        openverse.verify();
        commons.verify();
    }

    private ImagemBuscaService service(RestClient.Builder openverseBuilder, RestClient.Builder commonsBuilder) {
        return new ImagemBuscaService(openverseBuilder.build(), commonsBuilder.build(), Runnable::run);
    }

    private void assertQuery(String rawQuery, String expected) {
        String decoded = URLDecoder.decode(rawQuery, StandardCharsets.UTF_8);
        assertTrue(decoded.contains(expected), () -> "Expected query to contain " + expected + ", got " + decoded);
    }

    private String openverseDellResult() {
        return """
                {"results":[{"id":"dell-xps-13","url":"https://images.dell.com/xps-13.jpg",
                  "thumbnail":"https://images.dell.com/xps-13-small.jpg",
                  "foreign_landing_url":"https://www.dell.com/en-us/shop/xps",
                  "title":"Dell XPS 13","creator":"Dell","license":"by","license_version":"4.0",
                  "license_url":"https://creativecommons.org/licenses/by/4.0/",
                  "attribution":"Dell XPS 13 by Dell, CC BY 4.0","source":"flickr"}]}
                """;
    }

    private String commonsDellResult() {
        return """
                {"query":{"pages":{"123":{"pageid":123,"title":"File:Dell XPS 13.jpg","imageinfo":[{
                  "mime":"image/jpeg","url":"https://upload.wikimedia.org/xps-13.jpg",
                  "thumburl":"https://thumb.wikimedia.org/320px-xps-13.jpg",
                  "descriptionurl":"https://commons.wikimedia.org/wiki/File:Dell_XPS_13.jpg",
                  "extmetadata":{
                    "ObjectName":{"value":"Dell XPS 13"},
                    "LicenseShortName":{"value":"CC BY-SA 4.0"},
                    "LicenseUrl":{"value":"https://creativecommons.org/licenses/by-sa/4.0/"}
                  }
                }]}}}}
                """;
    }

    private String commonsRestrictedAcerResult() {
        return """
                {"query":{"pages":{"456":{"pageid":456,"title":"File:Acer Aspire 5.jpg","imageinfo":[{
                  "mime":"image/jpeg","url":"https://upload.wikimedia.org/acer-aspire-5.jpg",
                  "thumburl":"https://thumb.wikimedia.org/500px-acer-aspire-5.jpg",
                  "descriptionurl":"https://commons.wikimedia.org/wiki/File:Acer_Aspire_5.jpg",
                  "extmetadata":{
                    "ObjectName":{"value":"Acer Aspire 5"},
                    "LicenseShortName":{"value":"CC BY-NC 4.0"}
                  }
                }]}}}}
                """;
    }
}
