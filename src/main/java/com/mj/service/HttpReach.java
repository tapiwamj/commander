package com.mj.service;

import com.mj.Config;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public class HttpReach {
    private final Config configs = new Config();
    public CompletableFuture<HttpResponse<String>> httpRequest(String url, StopWatch stopWatch) {
        long timeOut = Long.parseLong(configs.props.getProperty("timeout"));
        try{
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(timeOut)) // max time to establish connection
                    .build();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(timeOut))
                    .GET()
                    .build();
            stopWatch.start();
            return client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .exceptionally(ex -> {
                        System.err.println("Request failed: " + ex.getMessage());
                        stopWatch.stop();
                        System.exit(1);
                        return null;
                    });
        }catch(Exception e){
            e.printStackTrace();
        }
        return null;
    }

    public CompletableFuture<HttpResponse<String>> httpPostRequest(String url, String data, String contentType, StopWatch stopWatch) {
        try {
            HttpClient client = HttpClient.newHttpClient();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", contentType) // change if sending form data
                    .POST(HttpRequest.BodyPublishers.ofString(data))
                    .build();
            stopWatch.start();
            return client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .completeOnTimeout(null, 10, TimeUnit.SECONDS);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }
}
