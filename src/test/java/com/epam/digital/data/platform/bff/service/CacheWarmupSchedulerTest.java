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

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.bff.config.CacheWarmupProperties;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class CacheWarmupSchedulerTest {

  @RegisterExtension
  static WireMockExtension wireMock = WireMockExtension.newInstance().build();

  @Test
  void hitsEveryEndpointForEverySupportedLanguage() {
    wireMock.stubFor(get(urlEqualTo("/cms/api/api/header")).willReturn(aResponse().withStatus(200)));
    wireMock.stubFor(get(urlEqualTo("/cms/api/api/footer")).willReturn(aResponse().withStatus(200)));

    var properties = new CacheWarmupProperties(
        true, 60_000L, wireMock.baseUrl(),
        List.of("en", "fr"),
        List.of("/cms/api/api/header", "/cms/api/api/footer"));
    var scheduler = new CacheWarmupScheduler(HttpClient.newHttpClient(), properties);

    scheduler.warmUp();

    wireMock.verify(2, getRequestedFor(urlEqualTo("/cms/api/api/header")));
    wireMock.verify(2, getRequestedFor(urlEqualTo("/cms/api/api/footer")));
  }

  @Test
  void continuesWarmingUpAfterAFailedRequest() {
    wireMock.stubFor(get(urlEqualTo("/cms/api/api/broken")).willReturn(aResponse().withStatus(500)));
    wireMock.stubFor(get(urlEqualTo("/cms/api/api/ok")).willReturn(aResponse().withStatus(200)));

    var properties = new CacheWarmupProperties(
        true, 60_000L, wireMock.baseUrl(),
        List.of("en"),
        List.of("/cms/api/api/broken", "/cms/api/api/ok"));
    var scheduler = new CacheWarmupScheduler(HttpClient.newHttpClient(), properties);

    scheduler.warmUp();

    wireMock.verify(1, getRequestedFor(urlEqualTo("/cms/api/api/ok")));
  }

  @Test
  void continuesWarmingUpAfterAnUpstreamIoFailure() throws Exception {
    var httpClient = mock(HttpClient.class);
    when(httpClient.send(any(HttpRequest.class), any())).thenThrow(new IOException("boom"));

    var properties = new CacheWarmupProperties(
        true, 60_000L, "http://cms.invalid", List.of("en"), List.of("/cms/api/api/broken"));
    var scheduler = new CacheWarmupScheduler(httpClient, properties);

    scheduler.warmUp();
  }

  @Test
  void restoresInterruptFlagWhenUpstreamCallIsInterrupted() throws Exception {
    var httpClient = mock(HttpClient.class);
    when(httpClient.send(any(HttpRequest.class), any())).thenThrow(new InterruptedException());

    var properties = new CacheWarmupProperties(
        true, 60_000L, "http://cms.invalid", List.of("en"), List.of("/cms/api/api/broken"));
    var scheduler = new CacheWarmupScheduler(httpClient, properties);

    try {
      scheduler.warmUp();
      assertThat(Thread.currentThread().isInterrupted()).isTrue();
    } finally {
      Thread.interrupted();
    }
  }
}
