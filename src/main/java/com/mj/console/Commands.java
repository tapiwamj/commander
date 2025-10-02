package com.mj.console;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mj.HttpReach;
import com.mj.Main;
import com.mj.data.Flags;
import com.mj.service.CommandActions;

import java.io.IOException;
import java.lang.reflect.Method;
import java.net.http.HttpResponse;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class Commands {
    private final String[] loadingCharacters = {"|", "/", "-", "\\"};
    public static CompletableFuture<Object> processfuture = null;
    private final Scanner scanner = new Scanner(System.in);
    private final Map<String, Object> commandsMap;
    private Flags flags = new Flags();
    private final CommandActions commandActions = new CommandActions();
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

        List<String> user_flags = commandPartsList.stream().filter(s -> s.startsWith("-")).toList();
        List<String> user_args = commandPartsList.stream().filter(s -> !s.startsWith("-")).toList();

        for(String user_flag : user_flags){
            if (!flags.checkFlagValid(user_flag)) {
                System.out.println("Invalid command: flag "+user_flag+" is invalid");
                return;
            }
        }
        String methodName = (String) command_actions.get("method");
        try {
            Method method = commandActions.getClass().getMethod(methodName);
            method.invoke(commandActions);
        }catch (Exception e){
            e.printStackTrace();
            return;
        }
    }
    private boolean checkFlags(List<String> user_flags) {
        for (String flag : user_flags) {
            if (!flags.checkFlagValid(flag)) {
                return false;
            }
        }
        return true;
    }

    public void runCommand(String flags, List<String> args) {
        new Thread(() -> {
            try {
                commandActions.startRequest("http://localhost:3000/test");
                int index = 0;
                while (!Commands.processfuture.isDone()) {
                    System.out.print("\r"+loadingCharacters[index]);
                    index++;
                    if (index >= loadingCharacters.length) {
                        index = 0;
                    }
                }
                System.out.println("\rDone processing request");
            } catch (Exception ex) {
                Thread.currentThread().interrupt();
            }
        }).start();
        try {
            Object result = Commands.processfuture.get();
            //processResult(result, flags)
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

    public void processFlags(){

    }
}
