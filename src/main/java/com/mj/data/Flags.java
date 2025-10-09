package com.mj.data;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mj.service.CommandActions;
import com.mj.service.JsonFormatter;

import java.net.http.HttpResponse;
import java.util.*;
import java.util.function.Function;

public class Flags {
    private final Map<String, Function<Object, String>> handlers = new HashMap<>();
    public static List<String> specialPrefixes = Arrays.asList("-repeat", "-threads", "-stopatcode");
    public static boolean repeatFlag =  false;
    public static boolean queryFlag =  false;
    public static boolean pQueryFlag = false;
    public static boolean stopAtCodePresent =  false;
//    public static boolean query =  false;


    public Flags() {
        handlers.put("-s", this::printStatus);
        handlers.put("-r", this::printRaw);
        handlers.put("-t", this::printTime);
        handlers.put("-h", this::printHeaders);
        handlers.put("-S", this::printSSL);
        handlers.put("-j", this::deadMethod);
        handlers.put("-x", this::deadMethod);
        handlers.put("-repeat", this::deadMethod);
        handlers.put("-delay", this::deadMethod);
        handlers.put("-stopatcode", this::deadMethod);
        handlers.put("-query", this::deadMethod);
        handlers.put("-pquery", this::deadMethod);
    }
    public List<String> getFlags(List<String> commandPartsList){
        List<String> user_flags = new ArrayList<>(
                commandPartsList.stream().filter(s -> s.startsWith("-")).toList()
        );
        return user_flags;
    }
    public void checkFlags(List<String> flags, List<String> commandPartsList) {
        for(String flag : flags){
            if (Objects.equals(flag, "-repeat")){
                Flags.repeatFlag = true;
                int index = commandPartsList.indexOf(flag);
                String flagArgs = commandPartsList.get(index+1).trim();
                String pattern = "\\d+,\\d+";
                if (!flagArgs.matches(pattern)) {
                    System.err.println("[Error] Invalid -repeat format. Use: -repeat count,delay, e.g. -repeat 100,500");
                    System.exit(1);
                }
                String[] parts = flagArgs.split(",");
                int count = Integer.parseInt(parts[0]);
                int delay = Integer.parseInt(parts[1]);
                if (count <= 0 || delay < 0) {
                    System.err.println("[Error] Spam count must be > 0 and delay must be >= 0.");
                    System.exit(1);
                }
            }
            else if (Objects.equals(flag, "-stopatcode")){
                if (!Flags.repeatFlag){
                    System.err.println("[Error] -stopatcode must be applied after the -repeat flag");
                    System.exit(1);
                }
                Flags.stopAtCodePresent = true;
                CommandActions.mustStopForCode = true;
                int index = commandPartsList.indexOf(flag);
                String flagArgs = commandPartsList.get(index+1).trim();
                int code;
                try {
                    code = Integer.parseInt(flagArgs);
                } catch (NumberFormatException e) {
                    System.err.println("[Error] stopatcode flag requires a whole number as its parameter, eg, stopatcode 429");
                    System.exit(1);
                    return;
                }
                if (code <= 0) {
                    System.err.println("[Error] Code  must be > 0.");
                    System.exit(1);
                }
            }
            else if (Objects.equals(flag, "-query") || Objects.equals(flag, "-pquery")){
                int index = commandPartsList.indexOf(flag);
                String flagArgs = commandPartsList.get(index+1).trim();
//                if (!flagArgs.startsWith("\"")) {
//                    System.out.println("[Error] The query must start with \"\"");
//                    System.exit(1);
//                }
                if (flag.equals("-query")) {
                    Flags.queryFlag = true;
                }else{
                    Flags.pQueryFlag = true;
                }
            }
            else{
                if (!checkFlagValid(flag)) {
                    System.err.println("Invalid command: flag "+flag+" is invalid");
                    System.exit(1);
                }
            }
        }
    }
    public void checkFlagNumberLimit(String flag, String rawflag, Integer limit){
        String numPart = flag.substring(8).trim();
        if (numPart.isEmpty()) {
            System.err.println("[Warning] No number provided for "+rawflag);
            System.exit(1);
        }
        try {
            int count = Integer.parseInt(numPart);
            if (count <= 0) {
                System.err.println("[Error] Invalid "+rawflag+" count: must be greater than 0.");
                System.exit(1);
            }
            if (count > limit) {
                System.err.println("[Warning] "+rawflag+" count too high (" + count + ") Max is "+ limit);
            }
        } catch (NumberFormatException e) {
            System.err.println("[Error] Invalid "+rawflag+" value. Use like: [flag][number]");
            System.exit(1);
        }
    }

    public boolean checkFlagValid(String flag) {
        if (!handlers.containsKey(flag)) {
            return false;
        }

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
        try{
            String headersJson = new ObjectMapper()
                    .writerWithDefaultPrettyPrinter()
                    .writeValueAsString(webResponse.headers().map());
            return "Headers:\n" + headersJson;
        }catch(Exception e){
            e.printStackTrace();
        }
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
