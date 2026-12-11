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

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Points at whatever CMS backs this proxy. Strapi is the concrete implementation used in the
 * real deployment, but nothing in this app depends on that — any CMS speaking plain HTTP/JSON
 * works.
 */
@ConfigurationProperties(prefix = "cms")
public record CmsProperties(String baseUrl) {
}
