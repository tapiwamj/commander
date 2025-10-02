package com.mj.data;

import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

public class Flags {
    private final Map<String, Function<HttpResponse<String>, String>> handlers = new HashMap<>();

    public Flags() {
        handlers.put("-s", this::printStatus);
//        handlers.put("-r", this::printRaw);
//        handlers.put("-t", this::printTime);
//        handlers.put("-H", this::printHeaders);
//        handlers.put("-S", this::printSSL);
//        handlers.put("-p", this::printPayloadSize);
    }
    public boolean checkFlagValid(String flag) {
        return handlers.containsKey(flag);
    }
    public void process(HttpResponse<String> response, List<String> flags) {
        List<String> flagResponses = new ArrayList<>();
        for (String flag : flags) {
            Function<HttpResponse<String>, String> handler = handlers.get(flag);
            if (handler != null) {
                flagResponses.add(handler.apply(response));
            }
        }
    }
    public String printStatus(HttpResponse<String> response){
        return "Response status: " + response.statusCode();
    }
}
