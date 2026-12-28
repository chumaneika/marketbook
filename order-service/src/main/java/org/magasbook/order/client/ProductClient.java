package org.magasbook.order.client;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.magasbook.order.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ProductClient {
    private final RestClient restClient;

    public ProductClient(@Value("${services.product:http://localhost:8083}") String baseUrl) {
        var httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        var requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(3));
        restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
    }

    public ProductSnapshot getProduct(UUID productId, String token) {
        try {
            ProductSnapshot product = restClient.get().uri("/api/v1/products/{id}", productId)
                    .headers(headers -> headers.setBearerAuth(token))
                    .retrieve().body(ProductSnapshot.class);
            if (product == null || !productId.equals(product.id()) || product.title() == null || product.price() == null
                    || product.price() < 0 || product.status() == null) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Invalid response from product service");
            }
            return product;
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ResourceNotFoundException("Product not found", exception);
        } catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.Forbidden exception) {
            throw new ResponseStatusException(exception.getStatusCode(), "Product lookup was not authorized", exception);
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Product service unavailable", exception);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ProductSnapshot(UUID id, String title, Integer price, String status,
            String author, String photo, Double weight, Integer quantity) {
    }
}
