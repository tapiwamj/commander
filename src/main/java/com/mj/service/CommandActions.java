package com.mj.service;

import com.mj.console.Commands;
import com.mj.dto.CommandResults;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class CommandActions {
    private final StopWatch stopWatch = new StopWatch();
    private final String[] loadingCharacters = {"|", "/", "-", "\\"};
    private final HttpReach httpReach = new HttpReach();
    private CommandResults commandResults = new CommandResults();

    public void startRequest(List<String> flags, List<String> url){
        try{
            if(url.size() > 1){
                Commands.printError("Error. Only one url argument is expected");
                return;
            }
            if(url.isEmpty()){
                Commands.printError("Error. No url argument is provided");
                return;
            }
            flags.add("-s");
            String urlString = url.getFirst();
            Commands.processFuture = new CompletableFuture<>();
            CompletableFuture<HttpResponse<String>> future = httpReach.httpRequest(urlString, stopWatch);
            future.thenAccept(r -> {
                stopWatch.stop();
                Map<String, Object> result = new HashMap<>();
                result.put("response", r);
                result.put("timeTaken", stopWatch.getElapsedTimeMillis());
                Commands.processFuture.complete(r);
                Commands.processResult(flags, result, commandResults);
            });
        }catch(Exception e){
            e.printStackTrace();
        }

    }
}
