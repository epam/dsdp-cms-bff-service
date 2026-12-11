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

package com.epam.digital.data.platform.bff.exception;

import lombok.Getter;
import org.springframework.http.ResponseEntity;

/**
 * Thrown from {@code @Cacheable} methods to carry a non-200 upstream CMS response back to the
 * controller without letting Spring Cache store it. The caller unwraps and relays the response
 * as-is.
 */
@Getter
public class NonCacheableCmsResponseException extends RuntimeException {

  private final ResponseEntity<byte[]> response;

  public NonCacheableCmsResponseException(ResponseEntity<byte[]> response) {
    super("Non-cacheable upstream response: " + response.getStatusCode());
    this.response = response;
  }
}
