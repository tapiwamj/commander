package com.mj.data;

import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

public class Flags {
    private final Map<String, Function<Object, String>> handlers = new HashMap<>();

    public Flags() {
        handlers.put("-s", this::printStatus);
//        handlers.put("-r", this::printRaw);
        handlers.put("-t", this::printTime);
//        handlers.put("-H", this::printHeaders);
//        handlers.put("-S", this::printSSL);
//        handlers.put("-p", this::printPayloadSize);
    }
    public boolean checkFlagValid(String flag) {
        return handlers.containsKey(flag);
    }
    public List<String> processFlags(Map<String, Object> response, List<String> flags) {
        HttpResponse<String> webResponse = (HttpResponse<String>) response.get("response");
        List<String> flagResponses = new ArrayList<>();
        for (String flag : flags) {
            Function<Object, String> handler = handlers.get(flag);
            if (handler != null) {
                flagResponses.add(handler.apply(webResponse));
            }
        }
        return flagResponses;
    }
    public String printStatus(Object response){
        Map<String, Object> responseMap = (Map<String, Object>) response;
        HttpResponse<String> webResponse = (HttpResponse<String>) responseMap.get("response");
        return "Response status: " + webResponse.statusCode();
    }
    public String printTime(Object response){
        Map<String, Object> responseMap = (Map<String, Object>) response;
        Double timeTaken = (Double) responseMap.get("time");
        return "Response time: " + timeTaken.toString();
    }
}
