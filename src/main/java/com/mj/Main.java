package com.mj;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mj.console.Commands;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Map;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws IOException, InterruptedException {
        ObjectMapper objectMapper = new ObjectMapper();
//        String flagArgs = "4,500";
//        String pattern = "\\d+,\\d+";
//        System.out.println(flagArgs.matches(pattern));
//        System.exit(1);
        Map<String, Object> commandsMap = null;
        try (InputStream input = Main.class.getClassLoader().getResourceAsStream("commands.json")) {
            if (input == null) {
                System.out.println("Commands file not found in resources!");
                return;
            }
            commandsMap = objectMapper.readValue(input, Map.class);
        } catch (IOException e) {
            e.printStackTrace();
            System.exit(1);
        }
        Commands commands = new Commands(commandsMap);
        if (args.length == 0) {
            try{
                commands.simulatedTest();
            }catch(Exception e){
                e.printStackTrace();
            }
        }else{
            System.out.println("Nothing to do, imma head out now...byeeee");
        }
    }
}
