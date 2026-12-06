package br.com.projetointegrador.manutencao.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class ImageSearchConfig {
    @Bean
    RestClient openverseRestClient() {
        return imageSearchClient("https://api.openverse.org");
    }

    @Bean
    RestClient wikimediaRestClient() {
        return imageSearchClient("https://commons.wikimedia.org");
    }

    @Bean(destroyMethod = "close")
    ExecutorService imageSearchExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }

    private RestClient imageSearchClient(String baseUrl) {
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        return RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.ACCEPT, "application/json")
                .defaultHeader(HttpHeaders.USER_AGENT, "AtivoDesk/1.0 (computer image search; local inventory)")
                .requestFactory(requestFactory)
                .build();
    }
}
