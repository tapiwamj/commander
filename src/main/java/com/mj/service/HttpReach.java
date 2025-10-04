package com.mj.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public class HttpReach {
    public CompletableFuture<HttpResponse<String>> httpRequest(String url, StopWatch stopWatch) {
        try{
            HttpClient client = HttpClient.newHttpClient();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();
            stopWatch.start();
            return client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .completeOnTimeout(null, 10, TimeUnit.SECONDS);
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
