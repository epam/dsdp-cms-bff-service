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

import com.epam.digital.data.platform.bff.exception.InvalidProxyPathException;
import com.epam.digital.data.platform.bff.exception.NonCacheableCmsResponseException;
import com.epam.digital.data.platform.bff.service.CmsProxyService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Collections;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Generic catch-all proxy: any CMS route reachable under {@code /api/**} is forwarded as-is.
 * This is the public CMS proxy API of this service.
 */
@RestController
@RequiredArgsConstructor
public class ProxyController {

  private static final String CMS_CONTENT_API_PATH = "(?s)/api/[a-z][a-z0-9-]*(/[A-Za-z0-9-]+)?/?([?].*)?";

  private final CmsProxyService cmsProxyService;

  @GetMapping("/api/**")
  public ResponseEntity<byte[]> proxyRequest(HttpServletRequest request) {
    var pathWithQuery = buildDownstreamPathWithLocale(request);
    if (!pathWithQuery.matches(CMS_CONTENT_API_PATH)) {
      throw new InvalidProxyPathException();
    }
    var requestHeaders = copyHeaders(request);
    try {
      return cmsProxyService.forwardRequest(pathWithQuery, requestHeaders);
    } catch (NonCacheableCmsResponseException e) {
      return e.getResponse();
    }
  }

  private String buildDownstreamPathWithLocale(HttpServletRequest request) {
    Locale locale = request.getLocale();
    var builder = UriComponentsBuilder.fromPath(request.getRequestURI());
    if (request.getQueryString() != null) {
      builder.query(request.getQueryString());
    }
    return builder.replaceQueryParam("locale", locale.getLanguage()).build().toUriString();
  }

  private HttpHeaders copyHeaders(HttpServletRequest request) {
    var headers = new HttpHeaders();
    Collections.list(request.getHeaderNames())
        .forEach(name -> Collections.list(request.getHeaders(name))
            .forEach(value -> headers.add(name, value)));
    return headers;
  }
}
