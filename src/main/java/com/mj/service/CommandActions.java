package com.mj.service;

import com.mj.console.Commands;
import com.mj.dto.CommandResults;

import javax.net.ssl.SSLSession;
import java.io.IOException;
import java.net.http.HttpResponse;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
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
            flags.add("-t");
            String urlString = url.getFirst();
            Commands.processFuture = new CompletableFuture<>();
            CompletableFuture<HttpResponse<String>> future = httpReach.httpRequest(urlString, stopWatch);
            future.thenAccept(r -> {
                stopWatch.stop();
                Map<String, Object> result = new HashMap<>();
                SSLSession sslSession = r.sslSession().orElse(null);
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
                result.put("response", r);
                result.put("timeTaken", stopWatch.getElapsedTimeMillis());
                Commands.processFuture.complete(r);
                Commands.processResult(flags, result, commandResults);
            });
        }catch(Exception e){
            e.printStackTrace();
        }
    }
//    public Object getSSL
}
