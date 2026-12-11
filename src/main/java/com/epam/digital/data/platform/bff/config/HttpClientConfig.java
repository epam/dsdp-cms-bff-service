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

package com.epam.digital.data.platform.bff.config;

import java.net.http.HttpClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HttpClientConfig {

  // properties.connectionPoolSize()/keepAliveTimeout() are applied as -Djdk.httpclient.*
  // JVM flags (see deploy-templates/templates/deployment.yaml) rather than via
  // System.setProperty here: the JDK caches those system properties the first time any
  // java.net.http class loads, which can happen before this bean runs (e.g. the OTel
  // javaagent touching those classes first), silently discarding a runtime setProperty call.
  @Bean
  public HttpClient cmsHttpClient(HttpClientProperties properties) {
    return HttpClient.newBuilder()
        .connectTimeout(properties.connectTimeout())
        .followRedirects(HttpClient.Redirect.NEVER)
        // The default HTTP_2 preference makes the client send h2c upgrade headers
        // (Connection: Upgrade, Upgrade: h2c) on every plaintext request. Strapi's
        // Node/Koa server doesn't reject or ignore that cleanly - it just never responds,
        // so the call hangs until the request timeout. Pin HTTP/1.1 to skip the upgrade.
        .version(HttpClient.Version.HTTP_1_1)
        .build();
  }
}
