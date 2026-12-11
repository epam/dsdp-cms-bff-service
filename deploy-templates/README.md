# cms-bff-service

![Version: 0.1.0](https://img.shields.io/badge/Version-0.1.0-informational?style=flat-square) ![Type: application](https://img.shields.io/badge/Type-application-informational?style=flat-square) ![AppVersion: 0.1.0-SNAPSHOT](https://img.shields.io/badge/AppVersion-0.1.0--SNAPSHOT-informational?style=flat-square)

Open-source caching reverse-proxy to a CMS backend

**Homepage:** <https://github.com/epam/dsdp-cms-bff-service>

## Maintainers

| Name | Email | Url |
| ---- | ------ | --- |
| DEV Team |  |  |

## Source Code

* <https://github.com/epam/dsdp-cms-bff-service>

## Values

| Key | Type | Default | Description |
|-----|------|---------|-------------|
| affinity | object | `{}` |  |
| automountServiceAccountToken | bool | `true` |  |
| autoscaling.hpa.enabled | bool | `false` |  |
| autoscaling.hpa.maxReplicas | int | `3` |  |
| autoscaling.hpa.minReplicas | int | `1` |  |
| cacheWarmup.baseUrl | string | `"http://example.com"` |  |
| cacheWarmup.enabled | bool | `false` |  |
| cacheWarmup.endpoints[0] | string | `"/cms/api/api/header"` |  |
| cacheWarmup.endpoints[10] | string | `"/cms/api/api/providers?pagination%5Bpage%5D=1&pagination%5BpageSize%5D=7"` |  |
| cacheWarmup.endpoints[1] | string | `"/cms/api/api/footer"` |  |
| cacheWarmup.endpoints[2] | string | `"/cms/api/api/home"` |  |
| cacheWarmup.endpoints[3] | string | `"/cms/api/api/global-content-setting"` |  |
| cacheWarmup.endpoints[4] | string | `"/cms/api/api/business-events"` |  |
| cacheWarmup.endpoints[5] | string | `"/cms/api/api/service-catalog"` |  |
| cacheWarmup.endpoints[6] | string | `"/cms/api/api/my-data"` |  |
| cacheWarmup.endpoints[7] | string | `"/cms/api/api/articles?pagination%5Bpage%5D=1&pagination%5BpageSize%5D=10&sort%5B0%5D=date%3Adesc"` |  |
| cacheWarmup.endpoints[8] | string | `"/cms/api/api/services?pagination%5Bpage%5D=1&pagination%5BpageSize%5D=10"` |  |
| cacheWarmup.endpoints[9] | string | `"/cms/api/api/categories?pagination%5BpageSize%5D=100"` |  |
| cacheWarmup.intervalMs | int | `60500` |  |
| cacheWarmup.supportedLanguages[0] | string | `"az"` |  |
| cacheWarmup.supportedLanguages[1] | string | `"en"` |  |
| cms.url | string | `"http://cms:1337"` |  |
| config.http.client.connectTimeout | string | `"5s"` |  |
| config.http.client.connectionPoolSize | int | `128` |  |
| config.http.client.keepAliveTimeout | string | `"20s"` |  |
| config.http.client.requestTimeout | string | `"30s"` |  |
| config.server.maxHttpRequestHeaderSize | string | `"32KB"` |  |
| config.server.tomcat.acceptCount | int | `32` |  |
| config.server.tomcat.connectionTimeout | string | `"5s"` |  |
| config.server.tomcat.keepAliveTimeout | string | `"20s"` |  |
| config.server.tomcat.maxConnections | int | `128` |  |
| config.server.tomcat.maxKeepAliveRequests | int | `100` |  |
| config.spring.cache.cacheNames | string | `"cms-response-cache"` |  |
| config.spring.cache.caffeine.spec | string | `"maximumSize=1000,expireAfterWrite=300s"` |  |
| config.spring.cache.type | string | `"caffeine"` |  |
| config.spring.threads.virtual.enabled | bool | `true` |  |
| config.tracing.samplingProbability | float | `0.1` |  |
| container.envVars | object | `{}` |  |
| container.livenessProbe | string | `"httpGet:\n  path: /actuator/health/liveness\n  port: {{ .Values.container.port }}\n  httpHeaders:\n    - name: X-B3-Sampled\n      value: \"0\"\ninitialDelaySeconds: 30\nperiodSeconds: 15\ntimeoutSeconds: 3\nfailureThreshold: 3\nsuccessThreshold: 1\n"` |  |
| container.port | int | `8080` |  |
| container.readinessProbe | string | `"httpGet:\n  path: /actuator/health/readiness\n  port: {{ .Values.container.port }}\n  httpHeaders:\n    - name: X-B3-Sampled\n      value: \"0\"\ninitialDelaySeconds: 20\nperiodSeconds: 10\ntimeoutSeconds: 3\nfailureThreshold: 3\nsuccessThreshold: 1\n"` |  |
| container.resources.limits | object | `{}` |  |
| container.resources.requests | object | `{}` |  |
| container.securityContext.runAsUser | int | `1001` |  |
| container.startupProbe | string | `""` |  |
| dnsPolicy | string | `"ClusterFirst"` |  |
| dnsWildcard | string | `"example.com"` |  |
| fullnameOverride | string | `""` |  |
| global.deploymentMode | string | `nil` |  |
| global.deploymentStrategy | string | `"Recreate"` |  |
| global.imagePullSecrets | list | `[]` |  |
| image.digest | string | `""` |  |
| image.pullPolicy | string | `"IfNotPresent"` |  |
| image.pullSecrets[0] | string | `"regcred"` |  |
| image.repository | string | `"cms-bff-service"` |  |
| image.tag | string | `"latest"` |  |
| ingress.enabled | bool | `true` |  |
| ingress.ingressClassName | string | `""` |  |
| initContainers | string | `""` |  |
| jaegerTracing.enabled | bool | `false` |  |
| lifecycleHooks | object | `{}` |  |
| logLevel | string | `"info"` |  |
| nameOverride | string | `""` |  |
| networkPolicy.enabled | bool | `true` |  |
| networkPolicy.extraIngressFrom | list | `[]` |  |
| networkPolicy.ingressFrom[0].podSelector.matchLabels."app.kubernetes.io/name" | string | `"kong"` |  |
| networkPolicy.ingressFrom[1].podSelector.matchLabels."app.kubernetes.io/name" | string | `"bp-settings-service"` |  |
| networkPolicy.ingressFrom[2].podSelector.matchLabels."app.kubernetes.io/name" | string | `"support-service"` |  |
| nodeSelector | object | `{}` |  |
| otelExporter.endpoint | string | `"http://jaeger-collector.opentelemetry-operator:4318/v1/traces"` |  |
| podAnnotations | object | `{}` |  |
| podSecurityContext.fsGroup | int | `1001` |  |
| replicas | int | `1` |  |
| schedulerName | string | `"default-scheduler"` |  |
| service.nodePort | string | `""` |  |
| service.port | int | `8080` |  |
| service.type | string | `"ClusterIP"` |  |
| serviceAccount.create | bool | `true` |  |
| serviceAccount.name | string | `"cms-bff-service"` |  |
| serviceMonitor.enabled | bool | `false` |  |
| serviceMonitor.interval | string | `"15s"` |  |
| serviceMonitor.scrapePath | string | `"/actuator/prometheus"` |  |
| terminationGracePeriodSeconds | int | `30` |  |
| tolerations | object | `{}` |  |
