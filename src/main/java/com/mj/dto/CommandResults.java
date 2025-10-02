package com.mj.dto;

import com.mj.data.Flags;

import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public class CommandResults {
    Flags flags = new Flags();
    public void processResult(Object result, List<String> flags) {
        if(result == null){
            return;
        }
        if(flags != null || !flags.isEmpty()){

        }
        HttpResponse<String> response = (HttpResponse<String>) result;
        switch (response.statusCode()){}
    }

    public void processFlags(HttpResponse<String> response,List<String> flags){
        List<String> processedFlags = new ArrayList<>();
        for(String flag:flags){
            //here
        }
    }
}
