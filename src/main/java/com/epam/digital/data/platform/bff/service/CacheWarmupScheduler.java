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

import com.epam.digital.data.platform.bff.config.CacheWarmupProperties;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Periodically re-requests every configured CMS endpoint, once per supported language, against
 * the public citizen-portal host. This warms Kong's own {@code proxy-cache} plugin — a separate
 * cache from this app's in-process Caffeine cache — so the first real visitor never pays the
 * CMS round-trip.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "cache-warmup", name = "enabled", havingValue = "true")
public class CacheWarmupScheduler {

  private final HttpClient cmsHttpClient;
  private final CacheWarmupProperties properties;

  @Scheduled(fixedDelayString = "${cache-warmup.interval-ms}")
  public void warmUp() {
    for (String endpoint : properties.endpoints()) {
      for (String language : properties.supportedLanguages()) {
        warmUpOne(endpoint, language);
      }
    }
  }

  private void warmUpOne(String endpoint, String language) {
    var uri = URI.create(properties.baseUrl() + endpoint);
    var request = HttpRequest.newBuilder(uri)
        .header("Accept-Language", language)
        .GET()
        .build();
    try {
      var response = cmsHttpClient.send(request, BodyHandlers.discarding());
      log.debug("Warmed up {} [{}] -> {}", endpoint, language, response.statusCode());
    } catch (Exception e) {
      if (e instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      log.warn("Cache warmup failed for {} [{}]: {}", endpoint, language, e.getMessage());
    }
  }
}
