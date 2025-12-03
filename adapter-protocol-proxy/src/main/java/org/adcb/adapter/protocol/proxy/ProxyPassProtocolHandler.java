package org.adcb.adapter.protocol.proxy;

import lombok.extern.slf4j.Slf4j;
import org.adcb.adapter.commons.*;
import org.adcb.adapter.spi.ProtocolHandler;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Protocol handler for direct HTTP proxy/pass-through between microservices.
 * Returns StandardResponse directly from downstream service.
 */
@Slf4j
@Component("PROXY_PASS")
public class ProxyPassProtocolHandler implements ProtocolHandler {

    private final WebClient webClient;

    public ProxyPassProtocolHandler(WebClient webClient) {
        this.webClient = webClient;
    }

    @Override
    public Object execute(ServiceMetadata config, Object requestBody) {
        try {
            HttpMethod method = HttpMethod.valueOf(config.getHttpMethod());
            WebClient.RequestBodyUriSpec req = webClient.method(method);
            req.uri(config.getEndpointUrl());

            if (config.getHeaders() != null) {
                config.getHeaders().forEach(req::header);
            }

            WebClient.RequestHeadersSpec<?> request = requestBody != null
                    ? req.bodyValue(requestBody) : req;

            // Deserialize directly to StandardResponse
            StandardResponse<?> response = request.retrieve()
                    .bodyToMono(StandardResponse.class)
                    .block();

            log.debug("Proxy pass-through response: {}", response);
            return response;

        } catch (WebClientResponseException e) {
            return buildErrorResponse(e, config);
        } catch (Exception e) {
            return buildGenericErrorResponse(e, config);
        }
    }

    private StandardResponse<Object> buildErrorResponse(WebClientResponseException e, ServiceMetadata config) {
        return StandardResponse.<Object>builder()
                .success(false)
                .status(ResponseStatus.ERROR)
                .error(ErrorDetails.builder()
                        .errorCode("PROXY_HTTP_" + e.getStatusCode().value())
                        .errorMessage(e.getStatusText())
                        .errorDescription(e.getResponseBodyAsString())
                        .category(ErrorCategory.TECHNICAL)
                        .severity(ErrorSeverity.HIGH)
                        .retryable(e.getStatusCode().is5xxServerError())
                        .downstreamService(config.getServiceName())
                        .httpStatusCode(e.getStatusCode().value())
                        .build())
                .serviceName(config.getServiceName())
                .protocol("PROXY_PASS")
                .timestamp(LocalDateTime.now())
                .build();
    }

    private StandardResponse<Object> buildGenericErrorResponse(Exception e, ServiceMetadata config) {
        return StandardResponse.<Object>builder()
                .success(false)
                .status(ResponseStatus.TECHNICAL_ERROR)
                .error(ErrorDetails.builder()
                        .errorCode("PROXY_ERROR")
                        .errorMessage(e.getMessage())
                        .category(ErrorCategory.TECHNICAL)
                        .severity(ErrorSeverity.HIGH)
                        .downstreamService(config.getServiceName())
                        .build())
                .serviceName(config.getServiceName())
                .protocol("PROXY_PASS")
                .timestamp(LocalDateTime.now())
                .build();
    }
}
