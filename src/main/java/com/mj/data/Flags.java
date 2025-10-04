package com.mj.data;

import com.mj.service.JsonFormatter;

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
        handlers.put("-r", this::printRaw);
        handlers.put("-t", this::printTime);
        handlers.put("-H", this::printHeaders);
        handlers.put("-S", this::printSSL);
        handlers.put("-j", this::deadMethod);
        handlers.put("-x", this::deadMethod);
//        handlers.put("-p", this::printPayloadSize);
    }
    public boolean checkFlagValid(String flag) {
        return handlers.containsKey(flag);
    }
    public String deadMethod(Object response){
        return "";
    }
    public List<String> processFlags(Map<String, Object> response, List<String> flags) {
        try{
            List<String> flagResponses = new ArrayList<>();
            for (String flag : flags) {
                Function<Object, String> handler = handlers.get(flag);
                if (handler != null) {
                    flagResponses.add(handler.apply(response));
                }
            }
            return flagResponses;
        }catch(Exception e){
            e.printStackTrace();
        }
        return null;
    }
    public String printStatus(Object response){
        Map<String, Object> responseMap = (Map<String, Object>) response;
        HttpResponse<String> webResponse = (HttpResponse<String>) responseMap.get("response");
        return "Response status/code: " + webResponse.statusCode();
    }
    public String printTime(Object response){
        Map<String, Object> responseMap = (Map<String, Object>) response;
        return "Response time: " + responseMap.get("timeTaken") + "ms";
    }
    public String printRaw(Object response){
        Map<String, Object> responseMap = (Map<String, Object>) response;
        HttpResponse<String> webResponse = (HttpResponse<String>) responseMap.get("response");
        if (JsonFormatter.isJson(webResponse.body())) {
            return "===Raw output:===\n\n" + JsonFormatter.printFormattedJson(webResponse.body()) + "\n\n===End of raw output===";
        }else{
            return "===Raw output:===\n\n" + webResponse.body() + "\n\n===End of raw output===";
        }
    }
    public String printHeaders(Object response){
        Map<String, Object> responseMap = (Map<String, Object>) response;
        HttpResponse<String> webResponse = (HttpResponse<String>) responseMap.get("response");
        return "Headers:\n" + webResponse.headers().toString();
    }
    public String printSSL(Object response){
        try{
            StringBuilder stringBuilder = new StringBuilder();
            Map<String, Object> responseMap = (Map<String, Object>) response;
            if (!responseMap.containsKey("sslInfo")) {
                return "No SSL certificate details available";
            }
            Map<String, Object> sslInfo = (Map<String, Object>) responseMap.get("sslInfo");
            List<Map<String, Object>> certificates = (List<Map<String, Object>>) sslInfo.get("certificates");
            for (Map<String, Object> certificate : certificates) {
                stringBuilder.append("\n--- Certificate ---\n");
                stringBuilder.append("Subject: ").append(certificate.get("subject")).append("\n");
                stringBuilder.append("Issuer: ").append(certificate.get("issuer")).append("\n");
                stringBuilder.append("Valid From: ").append(certificate.get("validFrom")).append("\n");
                stringBuilder.append("Valid To: ").append(certificate.get("validUntil")).append("\n");
                stringBuilder.append("Signature algorithm: ").append(certificate.get("sigAlg"));
                stringBuilder.append("\n--- Certificate End ---\n");
            }
            return "=== SSL details===\n" + stringBuilder.toString();
        }catch(Exception e){
            e.printStackTrace();
        }
        return "Nothing to show for SSL";
    }
}
