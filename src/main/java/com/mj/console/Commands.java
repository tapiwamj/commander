package com.mj.console;

import com.mj.Config;
import com.mj.Main;
import com.mj.data.Flags;
import com.mj.dto.CommandResults;
import com.mj.service.CommandActions;

import java.io.IOException;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class Commands {
    private final String[] loadingCharacters = {"|", "/", "-", "\\"};
    private final Config configs = new Config();
    public static CompletableFuture<Object> processFuture = null;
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
        List<String> user_flags = new ArrayList<>(
                commandPartsList.stream().filter(s -> s.startsWith("-")).toList()
        );
        List<String> user_args = commandPartsList.stream().filter(s -> !s.startsWith("-")).toList();

        for(String user_flag : user_flags){
            if (!flags.checkFlagValid(user_flag)) {
                System.out.println("Invalid command: flag "+user_flag+" is invalid");
                return;
            }
        }
        String methodName = (String) command_actions.get("method");
        try {
            Method method = commandActions.getClass().getMethod(methodName, List.class, List.class);
            new Thread(() -> {
                try {
                    method.invoke(commandActions, user_flags, user_args);
                    int index = 0;
                    while (!Commands.processFuture.isDone()) {
                        System.out.print("\r"+loadingCharacters[index]);
                        index++;
                        if (index >= loadingCharacters.length) {
                            index = 0;
                        }
                    }
                } catch (Exception ex) {
                    Thread.currentThread().interrupt();
                }
            }).start();

        }catch (Exception e){
            e.printStackTrace();
            return;
        }
    }
    public static void processResult(List<String> flags, Map<String, Object> result, CommandResults  commandResults) {
        List<String> parsedResults = commandResults.processResult(result, flags);
        for(String parsedResult : parsedResults){
            System.out.println("\r"+parsedResult);
        }
    }
    public void run() throws IOException, InterruptedException {
        String command;
        System.out.print("Ready to run. Type in a command: ");
        command = scanner.nextLine();
        processCommands("ping "+configs.props.getProperty("url"));
    }

    public void simulatedTest() throws IOException, InterruptedException {
        System.out.println("Simulated Test");
        processCommands("ping -S -r "+configs.props.getProperty("url"));
//        processCommands("ping -s localhost:3000/test");
    }

    public static void printError(String error){
        System.out.println(error);
    }
}
