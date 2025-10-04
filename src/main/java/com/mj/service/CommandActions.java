package com.mj.service;

import com.mj.console.Commands;
import com.mj.dto.CommandResults;

import javax.net.ssl.SSLSession;
import java.io.IOException;
import java.net.http.HttpResponse;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class CommandActions {
    private final StopWatch stopWatch = new StopWatch();
    private final String[] loadingCharacters = {"|", "/", "-", "\\"};
    private final HttpReach httpReach = new HttpReach();
    private CommandResults commandResults = new CommandResults();
    public static boolean mustStopForCode = false;
    public static int codeToStopFor;
    public static int lastHTTPCode;

    private void handleSpecialFlags(List<String> flags){
        for (String flag : flags) {
            if (flag.startsWith("-spam")) {
                String pattern = "-spam\\((\\d+)\\s*,\\s*(\\d+)\\)";
                Matcher matcher = Pattern.compile(pattern).matcher(flag);
                if (matcher.matches()) {
                    int count = Integer.parseInt(matcher.group(1));
                    int delay = Integer.parseInt(matcher.group(2));
                } else {
                    System.err.println("[Error] Invalid format. Use: -spam(count,delay) e.g., -spam(10,100)");
                }
            }
        }
    }

    public void startRequest(List<String> flags, Object url){
        try{
            List<String> urlList = (List<String>) url;
            String urlString = urlList.getLast();

            if(urlString.isEmpty()){
                Commands.printError("Error. No url argument is provided");
                return;
            }
            flags.addFirst("-s");
            flags.addFirst("-t");
            Set<String> set = new LinkedHashSet<>(flags);
            flags.clear();
            flags.addAll(set);
            Commands.processFuture = new CompletableFuture<>();
            CompletableFuture<HttpResponse<String>> future = httpReach.httpRequest(urlString, stopWatch);
            future.thenAccept(r -> {
                stopWatch.stop();
                handleHTTPResponse(r, flags);
            });
        }catch(Exception e){
            e.printStackTrace();
        }
    }
    public void sendPostData(List<String> flags, Object data){
        try{
            String type;
            flags.addFirst("-s");
            flags.addFirst("-t");
            Set<String> set = new LinkedHashSet<>(flags);
            flags.clear();
            flags.addAll(set);
            Map<String, Object> dataMap = (Map<String, Object>) data;
            Map<String, String> postData = (Map<String, String>) dataMap.get("postData");
            String urlString = dataMap.get("url").toString();
            String specialFlag = dataMap.get("specialFlag").toString();
            String query = buildFormData(postData, specialFlag);
            if (specialFlag.equals("-j")) {
                type = "application/json";
                flags.remove("-j");
            }else{
                type = "application/x-www-form-urlencoded";
                flags.remove("-x");

            }
            Commands.processFuture = new CompletableFuture<>();
            CompletableFuture<HttpResponse<String>> future = httpReach.httpPostRequest(urlString, query, type, stopWatch);
            future.thenAccept(r -> {
                stopWatch.stop();
                handleHTTPResponse(r, flags);
            });
        }catch(Exception e){
            e.printStackTrace();
        }

    }

    private String buildFormData(Map<String, String> params, String type) {
        if ("-x".equals(type)) {
            // Form-encoded: key1=value1&key2=value2
            return params.entrySet()
                    .stream()
                    .map(entry -> entry.getKey() + "=" + entry.getValue())
                    .collect(Collectors.joining("&"));
        } else if ("-j".equals(type)) {
            // JSON: { "key1": "value1", "key2": "value2" }
            return params.entrySet()
                    .stream()
                    .map(entry -> "\"" + entry.getKey() + "\": \"" + entry.getValue() + "\"")
                    .collect(Collectors.joining(", ", "{ ", " }"));
        } else {
            throw new IllegalArgumentException("Unsupported type: " + type);
        }
    }
    private void handleHTTPResponse(HttpResponse<String> response, List<String> flags) {
        Map<String, Object> result = new HashMap<>();
        if (flags.contains("-S")) {
            SSLSession sslSession = response.sslSession().orElse(null);
            if(sslSession != null){
                Map<String, Object> sslInfo = new HashMap<>();
                sslInfo.put("protocol", sslSession.getProtocol());
                sslInfo.put("cipherSuite", sslSession.getCipherSuite());
                try {
                    List<Map<String, Object>> certs = new ArrayList<>();
                    for (Certificate cert : sslSession.getPeerCertificates()) {
                        if (cert instanceof X509Certificate x509) {
                            Map<String, Object> certMap = new HashMap<>();
                            certMap.put("subject", x509.getSubjectDN().toString());
                            certMap.put("issuer", x509.getIssuerDN().toString());
                            certMap.put("validFrom", x509.getNotBefore());
                            certMap.put("validUntil", x509.getNotAfter());
                            certMap.put("sigAlg", x509.getSigAlgName());
                            certs.add(certMap);
                        }
                    }
                    sslInfo.put("certificates", certs);
                    result.put("sslInfo", sslInfo);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
        result.put("response", response);
        CommandActions.lastHTTPCode = response.statusCode();
        result.put("timeTaken", stopWatch.getElapsedTimeMillis());
        result.put("flags", flags);
        Commands.processFuture.complete(result);
    }
}
