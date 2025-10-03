package com.mj.dto;

import com.mj.console.Commands;
import com.mj.data.Flags;

import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

public class CommandResults {
    Flags flags = new Flags();
    public List<String> processResult(Map<String, Object> result, List<String> user_flags) {
//        System.out.println("Triggered");
        List<String> flagResponses = new ArrayList<>();
        List<String> resultResponses = new ArrayList<>();
        resultResponses.add("Done");
        try{
            HttpResponse<String> response = (HttpResponse<String>) result.get("response");
            if(result == null){
                return List.of("Connection timeout");
            }
            if(user_flags != null || !user_flags.isEmpty()){
                flagResponses.addAll(flags.processFlags(response, user_flags));
            }
            resultResponses.addAll(flagResponses);
            return resultResponses;
        }catch (Exception e){
            e.printStackTrace();
            return List.of(e.getMessage());
        }
    }
}
