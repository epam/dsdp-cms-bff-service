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

package com.epam.digital.data.platform.bff.controller;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@ActiveProfiles("test")
class ProxyControllerTest {

  @RegisterExtension
  static WireMockExtension wireMock = WireMockExtension.newInstance().build();

  @Autowired
  private TestRestTemplate restTemplate;

  @DynamicPropertySource
  static void cmsBaseUrl(DynamicPropertyRegistry registry) {
    registry.add("cms.base-url", wireMock::baseUrl);
  }

  @ParameterizedTest
  @ValueSource(strings = {
      "/api/http://internal-db/",
      "/api/services//internal-db:5432",
      "/api/@evil.com",
      "/api/services/../admin",
      "/api/%2e%2e/admin",
      "/api/services/%2e%2e",
      "/api/services;x/..",
      "/api/services/a%3Fstatus=draft",
      "/api/services/a/b",
      "/api/services/a%5Cevil",
      "/api/Services",
      "/api/articles/42/comments",
      "/api/"
  })
  void rejectsMalformedOrNestedApiPathsWithoutCallingCms(String path) {
    var response = restTemplate.getForEntity(path, String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    wireMock.verify(0, anyRequestedFor(anyUrl()));
  }

  @Test
  void proxiesToCmsAndRewritesLocaleFromAcceptLanguage() {
    wireMock.stubFor(get(urlEqualTo("/api/header?locale=en"))
        .willReturn(aResponse().withStatus(200)
            .withHeader("Content-Type", "application/json")
            .withBody("{\"data\":\"header-content\"}")));

    var headers = new HttpHeaders();
    headers.add("Accept-Language", "en-US,en;q=0.9");
    var response = restTemplate.exchange(
        "/api/header", HttpMethod.GET, new HttpEntity<>(headers), String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isEqualTo("{\"data\":\"header-content\"}");
    wireMock.verify(getRequestedFor(urlEqualTo("/api/header?locale=en")));
  }

  @Test
  void relaysNonOkResponsesWithoutCaching() {
    wireMock.stubFor(get(urlEqualTo("/api/missing?locale=en"))
        .willReturn(aResponse().withStatus(404).withBody("not found")));

    var headers = new HttpHeaders();
    headers.add("Accept-Language", "en");
    var response = restTemplate.exchange(
        "/api/missing", HttpMethod.GET, new HttpEntity<>(headers), String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
  }

  @Test
  void preservesExistingQueryParamsWhenRewritingLocale() {
    wireMock.stubFor(get(urlEqualTo("/api/search?term=foo&locale=en"))
        .willReturn(aResponse().withStatus(200).withBody("{\"data\":\"search\"}")));

    var headers = new HttpHeaders();
    headers.add("Accept-Language", "en");
    var response = restTemplate.exchange(
        "/api/search?term=foo", HttpMethod.GET, new HttpEntity<>(headers), String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    wireMock.verify(getRequestedFor(urlEqualTo("/api/search?term=foo&locale=en")));
  }

  @Test
  void relaysServerErrorResponses() {
    wireMock.stubFor(get(urlEqualTo("/api/down?locale=en"))
        .willReturn(aResponse().withStatus(503).withBody("unavailable")));

    var headers = new HttpHeaders();
    headers.add("Accept-Language", "en");
    var response = restTemplate.exchange(
        "/api/down", HttpMethod.GET, new HttpEntity<>(headers), String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
  }
}
