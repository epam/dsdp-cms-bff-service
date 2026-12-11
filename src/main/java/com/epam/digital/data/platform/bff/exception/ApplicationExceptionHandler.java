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

import com.epam.digital.data.platform.starter.errorhandling.dto.SystemErrorDto;
import com.epam.digital.data.platform.starter.errorhandling.BaseRestExceptionHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class ApplicationExceptionHandler extends BaseRestExceptionHandler {

  private static final String INVALID_PROXY_PATH = "Invalid proxy path";

  /** Maps an invalid proxy path to HTTP 400 with a generic message. */
  @ExceptionHandler(InvalidProxyPathException.class)
  public ResponseEntity<SystemErrorDto> handleInvalidProxyPath(InvalidProxyPathException exception) {
    log.warn("Rejected proxy request path");
    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(SystemErrorDto.builder()
            .code(String.valueOf(HttpStatus.BAD_REQUEST.value()))
            .message(INVALID_PROXY_PATH)
            .messageKey(INVALID_PROXY_PATH)
            .build());
  }
}
