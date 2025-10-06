package com.mj.console;

import com.mj.Config;
import com.mj.data.Flags;
import com.mj.data.ReferenceCommands;
import com.mj.dto.CommandResults;
import com.mj.service.CommandActions;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class Commands {
    private final ReferenceCommands referenceCommands = new ReferenceCommands();
    private final String[] loadingCharacters = {"|", "/", "-", "\\"};
    private final Config configs = new Config();
    public static CompletableFuture<Object> processFuture = null;
    private final Scanner scanner = new Scanner(System.in);
    private final Map<String, Object> customCommandRef;
    private Flags flags = new Flags();
    private final CommandResults commandResults = new CommandResults();
    public Commands(Map<String, Object> customCommandRef) {
        this.customCommandRef = (Map<String, Object>) customCommandRef.get("subcommands");
    }

    public void processCommands(String commands) throws IOException, InterruptedException {
        Pattern pattern = Pattern.compile("\"([^\"]*)\"|(\\S+)");
        Matcher matcher = pattern.matcher(commands);
        List<String> commandParts = new ArrayList<>();
        while (matcher.find()) {
            if (matcher.group(1) != null) {
                commandParts.add(matcher.group(1));
            } else {
                commandParts.add(matcher.group(2));
            }
        }
        String given_command = commandParts.get(0);
        if (customCommandRef.containsKey(given_command)) {
            Map<String, Object> specificCommandRef = (Map<String, Object>) customCommandRef.get(given_command);
            given_command = (String) specificCommandRef.get("command");
        }else{
            if (!referenceCommands.commandHandlers.containsKey(given_command)) {
                System.out.println("Invalid command: "+given_command);
                System.exit(1);
            }
        }

        List<String> commandPartsList = commandParts.subList(1, commandParts.size()).stream()
                .map(String::trim)           // trim each element
                .filter(s -> !s.isEmpty())   // optional: remove empty strings
                .distinct()                  // remove duplicates
                .collect(Collectors.toList());
        List<String> userFlags = flags.getFlags(commandPartsList);
        flags.checkFlags(userFlags, commandPartsList);
        commandConnector(given_command, commandPartsList, customCommandRef);
    }
    public void commandConnector(String commandKey, List<String> commandPartsList, Map<String, Object> customCommandRef) {
        Object args;
        Map<String,Object> tempMap = new HashMap<>();
        if(Objects.equals(commandKey, "post")){
            Map<String, Object> specificCommandRef = (Map<String, Object>)customCommandRef.get(commandKey);
            List<String> fields = List.class.cast(specificCommandRef.get("fields"));
            tempMap.put("fields", fields);
            tempMap.put("commandPartsList", commandPartsList);
            args = tempMap;
            referenceCommands.prePostCommand(args);
        }else{
            args = commandPartsList;
        }
        if (Flags.repeatFlag){
            int stopAtCode;
            int index = commandPartsList.indexOf("-repeat");
            String flagArgs = commandPartsList.get(index+1);
            String[] parts = flagArgs.split(",");
            Integer frequency = Integer.parseInt(parts[0]);
            Integer delay = Integer.parseInt(parts[1]);
            if (Flags.stopAtCodePresent){
                int sacIndex = commandPartsList.indexOf("-stopatcode");
                String sacArgs = commandPartsList.get(sacIndex+1);
                stopAtCode = Integer.parseInt(sacArgs);
                CommandActions.codeToStopFor = stopAtCode;
            }
            spamRecursion(frequency, delay, commandKey, args, 1);
            return;
        }
        if (Flags.queryFlag){
            int index = commandPartsList.indexOf("-query");
            String query = commandPartsList.get(index+1);
            args = query;
            referenceCommands.commandHandlers.get(commandKey).accept(args);
            return;
        }
        execute(commandKey, args);
    }
    private void spamRecursion(Integer frequency, Integer delay, String commandKey, Object args, Integer currentCount) {
        try{
            boolean stopRecursion = false;
            System.out.println("Request " + currentCount);
            execute(commandKey, args);
            Thread.sleep(delay);
            System.out.println("---Request end---");
            if(CommandActions.mustStopForCode){
                if (CommandActions.lastHTTPCode == CommandActions.codeToStopFor){
                    //do something to stop the recursion
                    stopRecursion = true;
                }
            }
            if (!stopRecursion){
                if (currentCount < frequency) {
                    currentCount  = currentCount + 1;
                    spamRecursion(frequency, delay, commandKey, args, currentCount);
                }
            }
        }catch (Exception e){
            e.printStackTrace();
        }
    }
    private void execute(String commandKey, Object args){
        Commands.processFuture = new CompletableFuture<>();
        referenceCommands.commandHandlers.get(commandKey).accept(args);
        if (Commands.processFuture != null) {
            Object results = Commands.processFuture.join();
            Map<String, Object> processResult = (Map<String, Object>) results;
            List<String> resultsFlag = (List<String>) processResult.get("flags");
            processFutureResult(resultsFlag, processResult);
            Commands.processFuture = null;
        }
    }

    public void processFutureResult(List<String> flags, Map<String, Object> result) {
        List<String> parsedResults;
        parsedResults = commandResults.resultProcessor(result, flags);
        for(String parsedResult : parsedResults){
            System.out.println(parsedResult);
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
        processCommands("ping "+configs.props.getProperty("url"));
//        processCommands("post -j -r "+configs.props.getProperty("url"));
//        processCommands("post -j -spam 2,500 "+configs.props.getProperty("url"));
//        processCommands("hemp "+configs.props.getProperty("url"));
//            processCommands("db -query \"SELECT * FROM states LIMIT 10;\"");
    }

    public static void printError(String error){
        System.out.println(error);
    }
}
