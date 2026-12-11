/*
 * Copyright 2026 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */

package com.epam.digital.data.platform.bff.service;

import com.epam.digital.data.platform.bff.config.CmsProperties;
import com.epam.digital.data.platform.bff.config.HttpClientProperties;
import com.epam.digital.data.platform.bff.exception.NonCacheableCmsResponseException;
import com.epam.digital.data.platform.starter.errorhandling.dto.SystemErrorDto;
import com.epam.digital.data.platform.starter.errorhandling.exception.RestSystemException;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

/**
 * Caching reverse proxy to the CMS backing this portal (Strapi in the deployment, but this
 * class is CMS-agnostic). Only 200 responses are cached (by request path); any other status is
 * relayed as-is via {@link NonCacheableCmsResponseException} so {@code @Cacheable} never stores
 * an error response.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CmsProxyService {

  // java.net.http.HttpClient refuses these on outgoing requests (it sets them itself), on top
  // of the usual hop-by-hop headers that must not be forwarded as-is.
  private static final Set<String> HOP_BY_HOP_REQUEST_HEADERS =
      Set.of("host", "content-length", "connection", "transfer-encoding", "upgrade", "expect");
  private static final Set<String> HOP_BY_HOP_RESPONSE_HEADERS =
      Set.of("connection", "transfer-encoding", "content-length");

  private final HttpClient cmsHttpClient;
  private final CmsProperties cmsProperties;
  private final HttpClientProperties httpClientProperties;

  @Cacheable(cacheNames = "cms-response-cache", key = "#pathWithQuery", sync = true)
  public ResponseEntity<byte[]> forwardRequest(String pathWithQuery, HttpHeaders requestHeaders) {
    var upstreamUri = URI.create(cmsProperties.baseUrl() + pathWithQuery);
    var requestBuilder = HttpRequest.newBuilder(upstreamUri)
        .timeout(httpClientProperties.requestTimeout())
        .GET();
    requestHeaders.forEach((name, values) -> {
      if (!HOP_BY_HOP_REQUEST_HEADERS.contains(name.toLowerCase())) {
        values.forEach(value -> requestBuilder.header(name, value));
      }
    });

    HttpResponse<byte[]> upstreamResponse;
    try {
      upstreamResponse = sendWithRetry(requestBuilder.build(), upstreamUri);
    } catch (IOException | InterruptedException e) {
      if (e instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      log.error("Failed to reach CMS at {}", upstreamUri, e);
      throw new RestSystemException(
          SystemErrorDto.builder()
              .code("CMS_UNAVAILABLE")
              .message("Upstream CMS is unavailable")
              .messageKey("cms.unavailable")
              .build(),
          HttpStatus.BAD_GATEWAY);
    }

    var responseHeaders = new HttpHeaders();
    upstreamResponse.headers().map().forEach((name, values) -> {
      if (!HOP_BY_HOP_RESPONSE_HEADERS.contains(name.toLowerCase())) {
        responseHeaders.addAll(name, values);
      }
    });

    var status = HttpStatus.valueOf(upstreamResponse.statusCode());
    var response = ResponseEntity.status(status).headers(responseHeaders).body(upstreamResponse.body());

    if (status != HttpStatus.OK) {
      throw new NonCacheableCmsResponseException(response);
    }
    return response;
  }

  /**
   * One retry on {@link IOException}. The shared {@link HttpClient} pools keep-alive
   * connections; if the CMS pod behind the upstream Service was replaced, a pooled connection
   * can be left pointing at nothing and hang until the request timeout. The JDK client drops
   * such a connection from the pool on I/O failure, so a retry opens a fresh one instead of
   * repeating the same dead socket.
   */
  private HttpResponse<byte[]> sendWithRetry(HttpRequest request, URI upstreamUri)
      throws IOException, InterruptedException {
    try {
      return cmsHttpClient.send(request, BodyHandlers.ofByteArray());
    } catch (IOException e) {
      log.warn("Retrying CMS request to {} after {}", upstreamUri, e.toString());
      return cmsHttpClient.send(request, BodyHandlers.ofByteArray());
    }
  }
}
