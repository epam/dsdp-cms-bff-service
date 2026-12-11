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
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.epam.digital.data.platform.bff.config.CmsProperties;
import com.epam.digital.data.platform.bff.config.HttpClientProperties;
import com.epam.digital.data.platform.starter.errorhandling.exception.RestSystemException;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
@ActiveProfiles("test")
class CmsProxyServiceTest {

  @RegisterExtension
  static WireMockExtension wireMock = WireMockExtension.newInstance().build();

  @Autowired
  private CmsProxyService cmsProxyService;

  @DynamicPropertySource
  static void cmsBaseUrl(DynamicPropertyRegistry registry) {
    registry.add("cms.base-url", wireMock::baseUrl);
  }

  @Test
  void cachesRepeatedRequestsForTheSamePath() {
    wireMock.stubFor(get(urlEqualTo("/api/footer?locale=en"))
        .willReturn(aResponse().withStatus(200)
            .withHeader("Content-Type", "application/json")
            .withBody("{\"data\":\"footer\"}")));

    var headers = new HttpHeaders();
    var first = cmsProxyService.forwardRequest("/api/footer?locale=en", headers);
    var second = cmsProxyService.forwardRequest("/api/footer?locale=en", headers);

    assertThat(first.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(second.getBody()).isEqualTo(first.getBody());
    wireMock.verify(1, com.github.tomakehurst.wiremock.client.WireMock
        .getRequestedFor(urlEqualTo("/api/footer?locale=en")));
  }

  @Test
  void doesNotCacheNonOkResponses() {
    wireMock.stubFor(get(urlEqualTo("/api/broken?locale=en"))
        .willReturn(aResponse().withStatus(500).withBody("boom")));

    var headers = new HttpHeaders();
    assertThatNonCacheableIsThrown(headers);
    assertThatNonCacheableIsThrown(headers);

    wireMock.verify(2, com.github.tomakehurst.wiremock.client.WireMock
        .getRequestedFor(urlEqualTo("/api/broken?locale=en")));
  }

  private void assertThatNonCacheableIsThrown(HttpHeaders headers) {
    try {
      cmsProxyService.forwardRequest("/api/broken?locale=en", headers);
    } catch (com.epam.digital.data.platform.bff.exception.NonCacheableCmsResponseException e) {
      assertThat(e.getResponse().getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }
  }

  @Test
  void wrapsIoExceptionFromUpstreamAsBadGateway() throws Exception {
    var httpClient = mock(HttpClient.class);
    when(httpClient.send(any(HttpRequest.class), any())).thenThrow(new IOException("boom"));
    var service = new CmsProxyService(httpClient, new CmsProperties("http://cms.invalid"),
        new HttpClientProperties(Duration.ofSeconds(1), 1, Duration.ofSeconds(1), Duration.ofSeconds(1)));

    assertThatThrownBy(() -> service.forwardRequest("/api/down?locale=en", new HttpHeaders()))
        .isInstanceOf(RestSystemException.class)
        .extracting(e -> ((RestSystemException) e).getHttpStatus())
        .isEqualTo(HttpStatus.BAD_GATEWAY);
  }

  @Test
  void restoresInterruptFlagWhenUpstreamCallIsInterrupted() throws Exception {
    var httpClient = mock(HttpClient.class);
    when(httpClient.send(any(HttpRequest.class), any())).thenThrow(new InterruptedException());
    var service = new CmsProxyService(httpClient, new CmsProperties("http://cms.invalid"),
        new HttpClientProperties(Duration.ofSeconds(1), 1, Duration.ofSeconds(1), Duration.ofSeconds(1)));

    try {
      assertThatThrownBy(() -> service.forwardRequest("/api/down?locale=en", new HttpHeaders()))
          .isInstanceOf(RestSystemException.class);
      assertThat(Thread.currentThread().isInterrupted()).isTrue();
    } finally {
      Thread.interrupted();
    }
  }
}
