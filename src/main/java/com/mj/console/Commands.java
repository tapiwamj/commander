package com.mj.console;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mj.HttpReach;
import com.mj.Main;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.net.http.HttpResponse;
import java.sql.SQLOutput;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public class Commands {
    private final String[] loadingCharacters = {"|", "/", "-", "\\"};
    private final Scanner scanner = new Scanner(System.in);
    private final HttpReach httpReach = new HttpReach();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Map<String, Object> commandsMap;
    public Commands(Map<String, Object> commandsMap) {
        this.commandsMap = (Map<String, Object>) commandsMap.get("subcommands");
    }
    public void processCommands(String commands) throws IOException, InterruptedException {
        String[] commandParts = commands.split(" ");
        String given_command = commandParts[0];
        if (!commandsMap.containsKey(given_command)) {
            System.out.println("Invalid command");
            return;
        }
        String[] commandOptionsString = Arrays.copyOfRange(commandParts, 1, commandParts.length);

        List<String> commandPartsList = Arrays.asList(commandOptionsString);
        Map<String, Object> command_actions = (Map<String, Object>) commandsMap.get(given_command);
        boolean hasArgs = command_actions.containsKey("args");
        boolean hasFlags = command_actions.containsKey("flags");
        List<String> user_flags = hasFlags
                ? commandPartsList.stream().filter(s -> s.startsWith("-")).toList()
                : List.of();
        List<String> user_args = hasArgs
                ? commandPartsList.stream().filter(s -> !s.startsWith("-")).toList()
                : List.of();
        if (hasFlags) {
            List<String> stored_flags = (List<String>) command_actions.get("flags");
            if (user_flags.isEmpty()) {
                System.out.println("No flags specified");
                return;
            }
            if(!checkFlags(user_flags, stored_flags)){
                System.out.println("Unkown flags");
                return;
            };
        }
        if (hasArgs) {
            List<String> stored_args = (List<String>) command_actions.get("args");
            if (user_args.isEmpty()) {
                System.out.println("No args specified");
                return;
            }
        }
        String methodName = (String) command_actions.get("method");
        try {
            Method method;
            if (hasArgs && hasFlags) {
                method = this.getClass().getMethod(methodName, List.class, List.class);
                method.invoke(this, user_args, user_flags);
            } else if (hasArgs) {
                method = this.getClass().getMethod(methodName, List.class);
                method.invoke(this, user_args);
            } else if (hasFlags) {
                method = this.getClass().getMethod(methodName, List.class);
                method.invoke(this, user_flags);
            } else {
                method = this.getClass().getMethod(methodName);
                method.invoke(this);
            }
        }catch (Exception e){
            e.printStackTrace();
            return;
        }
    }
    private boolean checkFlags(List<String> user_flags, List<String> stored_flags) {
        for (String flag : user_flags) {
            if (!stored_flags.contains(flag)) {
                return  false;
            }
        }
        return true;

    }

    public void testConnection(){
        try{
            startRequest("http://localhost:3000/test");
        }catch (Exception e){
            e.printStackTrace();
        }
    }
    public void run() throws IOException, InterruptedException {
        String command;
        System.out.print("Ready to run. Type in a command: ");
        command = scanner.nextLine();
        processCommands(command);
    }
    private void startRequest(String url) throws IOException, InterruptedException{
        CompletableFuture<HttpResponse<String>> future = httpReach.httpRequest(this, url);
        Thread loaderThread = new Thread(() -> {
            try {
                int index = 0;
                while (!future.isDone()) {
                    System.out.print("\r"+loadingCharacters[index]);
                    index++;
                    if (index >= loadingCharacters.length) {
                        index = 0;
                    }
                    Thread.sleep(100);
                }
                System.out.print("\r\033[K");
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        });
        loaderThread.start();
        future.thenAccept(r -> {
            System.out.println("\nDone!");
            System.out.println("Status: " + r.statusCode());
            System.out.println("Body length: " + r.body().length());
        });
    }
}
