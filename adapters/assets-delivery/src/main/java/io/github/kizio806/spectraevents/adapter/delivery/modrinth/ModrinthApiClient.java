package io.github.kizio806.spectraevents.adapter.delivery.modrinth;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/** Minimal HTTP client for reading public data from Modrinth API. */
public class ModrinthApiClient {

  private static final String DEFAULT_API_BASE = "https://api.modrinth.com/v2";
  private final String apiBase;
  private final HttpClient httpClient;
  private final String userAgent;

  public ModrinthApiClient(String pluginVersion) {
    this(
        DEFAULT_API_BASE,
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build(),
        "SpectraEvents/" + pluginVersion);
  }

  ModrinthApiClient(String apiBase, HttpClient httpClient, String userAgent) {
    this.apiBase = Objects.requireNonNull(apiBase, "apiBase");
    this.httpClient = Objects.requireNonNull(httpClient, "httpClient");
    this.userAgent = Objects.requireNonNull(userAgent, "userAgent");
  }

  /** Fetch project versions matching loaders and game_versions. */
  public CompletableFuture<String> getProjectVersions(
      String projectId, String loader, String gameVersion) {
    String encodedLoader =
        java.net.URLEncoder.encode("[\"" + loader + "\"]", java.nio.charset.StandardCharsets.UTF_8);
    String encodedGameVersion =
        java.net.URLEncoder.encode(
            "[\"" + gameVersion + "\"]", java.nio.charset.StandardCharsets.UTF_8);
    String url =
        String.format(
            "%s/project/%s/version?loaders=%s&game_versions=%s",
            apiBase,
            java.net.URLEncoder.encode(projectId, java.nio.charset.StandardCharsets.UTF_8),
            encodedLoader,
            encodedGameVersion);

    HttpRequest request =
        HttpRequest.newBuilder()
            .uri(URI.create(url))
            .header("User-Agent", userAgent)
            .timeout(Duration.ofSeconds(10))
            .GET()
            .build();

    return httpClient
        .sendAsync(request, HttpResponse.BodyHandlers.ofString())
        .handle(
            (response, failure) -> {
              if (failure != null) {
                Throwable cause =
                    failure instanceof java.util.concurrent.CompletionException
                            && failure.getCause() != null
                        ? failure.getCause()
                        : failure;
                if (cause instanceof InterruptedException) {
                  Thread.currentThread().interrupt();
                  throw new IllegalStateException(
                      "Interrupted while contacting Modrinth API", cause);
                }
                if (cause instanceof RuntimeException runtimeException) {
                  throw runtimeException;
                }
                throw new IllegalStateException("Failed to contact Modrinth API", cause);
              }
              final int statusOk = 200;
              final int statusNotFound = 404;
              if (response.statusCode() == statusOk) {
                return response.body();
              } else if (response.statusCode() == statusNotFound) {
                throw new IllegalStateException("Modrinth project not found: " + projectId);
              } else {
                throw new IllegalStateException(
                    "Modrinth API returned status " + response.statusCode());
              }
            });
  }
}
