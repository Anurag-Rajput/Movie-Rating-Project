package com.javabrains.movieinfo.config;

import java.time.Duration;
import io.micrometer.common.KeyValue;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.http.client.observation.ClientHttpObservationDocumentation.HighCardinalityKeyNames;
import org.springframework.http.client.observation.ClientRequestObservationContext;
import org.springframework.http.client.observation.DefaultClientRequestObservationConvention;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

@Configuration
public class MovieInfoConfiguration {
    @Bean
    public RestClient restClient(ObservationRegistry observationRegistry) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(1000));
        requestFactory.setReadTimeout(Duration.ofMillis(2000));
        return RestClient.builder()
                .requestFactory(requestFactory)
                .observationRegistry(observationRegistry)
                .observationConvention(new QueryRedactingObservationConvention())
                .build();
    }

    private static final class QueryRedactingObservationConvention extends DefaultClientRequestObservationConvention {
        @Override
        protected KeyValue requestUri(ClientRequestObservationContext context) {
            if (context.getCarrier() == null) {
                return super.requestUri(context);
            }
            String uriWithoutQuery = UriComponentsBuilder.fromUri(context.getCarrier().getURI())
                    .replaceQuery(null)
                    .replaceFragment(null)
                    .build()
                    .toUriString();
            return KeyValue.of(HighCardinalityKeyNames.HTTP_URL, uriWithoutQuery);
        }
    }
}
