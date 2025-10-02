package com.mj.service;

import com.mj.HttpReach;
import com.mj.console.Commands;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;

public class CommandActions {
    private final String[] loadingCharacters = {"|", "/", "-", "\\"};
    private final HttpReach httpReach = new HttpReach();

    public void startRequest(String url) throws IOException, InterruptedException{
        Commands.processfuture = new CompletableFuture<>();
        CompletableFuture<HttpResponse<String>> future = httpReach.httpRequest(url);
        future.thenAccept(r -> {
            Commands.processfuture.complete(r);
        });
    }
}
