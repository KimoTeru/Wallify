# `:core:network`

All communication with the backend: Ktor client, API classes, request and response models with mappers, network
monitoring. There must be no cache, repositories or decisions about what to show on the screen here.

## Connections

```mermaid
flowchart LR
    apps["androidApp, desktopApp"] --> network
    data["core:data"] --> network
    network["core:network"] --> common["core:common"]
    network --> model["core:model"]
    network --> ktor["Ktor"]
    ktor --> backend["Backend API"]

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef data fill:#3a1a30,stroke:#ff6b9d,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class network self
    class apps ui
    class data data
    class model domain
    class common,ktor,backend base
```

## Inside

```mermaid
flowchart TB
    remote["XxxRemoteDataSource (core:data)"]
    api["PhotosApi and other Apis"]
    execute["executeRequest"]
    response["PhotoResponse.toDomain()"]
    factory["HttpClientFactory"]
    client["HttpClient"]
    auth["AuthHeadersPlugin"]
    stats["RequestStatsPlugin"]
    headers["HeadersCollectorRepository"]
    expiry["SessionExpiryCollector"]
    collector["RequestStatsCollector"]

    remote --> api
    api --> execute
    api --> client
    remote -->|"mapping"| response
    factory -->|"creates"| client
    client --> auth
    client --> stats
    auth -->|"token, language"| headers
    auth -->|"401"| expiry
    stats -->|"rate limit"| collector

    classDef self fill:#241f4d,stroke:#a78bfa,stroke-width:3px,color:#fff
    classDef ui fill:#16233f,stroke:#6d8bff,color:#fff
    classDef data fill:#3a1a30,stroke:#ff6b9d,color:#fff
    classDef domain fill:#3a2a12,stroke:#ffb84d,color:#fff
    classDef base fill:#1f2328,stroke:#8b949e,color:#fff
    class api,execute,response,factory,client,auth,stats,headers,expiry,collector self
    class remote data
```

Separate from this path: `DownloadHttpClient` (files, without API headers) and `NetworkMonitor` (whether there is
internet).

## Where to start

| Task | File |
|---|---|
| New endpoint | [api/](src/commonMain/kotlin/org/kimoteru/wallify/core/network/api) |
| Request or response model | [model/](src/commonMain/kotlin/org/kimoteru/wallify/core/network/model) |
| Error parsing | [ExecuteRequest.kt](src/commonMain/kotlin/org/kimoteru/wallify/core/network/response/ExecuteRequest.kt) |
| Client setup | [HttpClientFactory.kt][client-factory] |
| Backend address and headers | [ApiNetworkConfig.kt][api-config] |
| Registration in Koin | [NetworkModule.kt](src/commonMain/kotlin/org/kimoteru/wallify/core/network/NetworkModule.kt) |

[client-factory]: src/commonMain/kotlin/org/kimoteru/wallify/core/network/client/HttpClientFactory.kt
[api-config]: src/commonMain/kotlin/org/kimoteru/wallify/core/network/config/ApiNetworkConfig.kt

## Rules

- [data.md § Network](../../docs/architecture/data.md#network)
- [data.md § Photo backend](../../docs/architecture/data.md#photo-backend)
- [config-and-secrets.md](../../docs/setup/config-and-secrets.md): keys