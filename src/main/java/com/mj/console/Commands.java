package com.mj.console;

import com.mj.Config;
import com.mj.data.Flags;
import com.mj.data.ReferenceCommands;
import com.mj.dto.CommandResults;
import com.mj.service.CommandActions;

import java.io.IOException;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public class Commands {
    private final ReferenceCommands referenceCommands = new ReferenceCommands();
    private final String[] loadingCharacters = {"|", "/", "-", "\\"};
    private final Config configs = new Config();
    public static CompletableFuture<Object> processFuture = null;
    private final Scanner scanner = new Scanner(System.in);
    private final Map<String, Object> customCommandRef;
    private Flags flags = new Flags();
    private final CommandActions commandActions = new CommandActions();
    private final CommandResults commandResults = new CommandResults();
    public Commands(Map<String, Object> customCommandRef) {
        this.customCommandRef = (Map<String, Object>) customCommandRef.get("subcommands");
    }

    public void processCommands(String commands) throws IOException, InterruptedException {
        String[] commandParts = commands.split(" ");
        String given_command = commandParts[0];
        if (!referenceCommands.commandHandlers.containsKey(given_command)) {
            System.out.println("Invalid command: "+given_command);
            System.exit(1);
        }
        String connectedCommand = given_command;
        System.out.println("Connecting to "+connectedCommand);
        String[] commandOptionsString = Arrays.copyOfRange(commandParts, 1, commandParts.length);
        List<String> commandPartsList = Arrays.stream(commandOptionsString)
                .map(String::trim)           // trim each element
                .filter(s -> !s.isEmpty())   // optional: remove empty strings
                .distinct()                  // remove duplicates
                .collect(Collectors.toList());
        List<String> userFlags = flags.getFlags(commandPartsList);
        flags.checkFlags(userFlags, commandPartsList);
        commandConnector(connectedCommand, commandPartsList, customCommandRef);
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
        if (Flags.spamPresent){
            int stopAtCode;
            int index = commandPartsList.indexOf("-spam");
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
            executeWithSpam(frequency, delay, commandKey, args, 1);
        }else{
            execute(commandKey, args);
        }
    }
    public void executeWithSpam(Integer frequency, Integer delay, String commandKey, Object args, Integer currentCount) {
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
                    executeWithSpam(frequency, delay, commandKey, args, currentCount);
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
    private void execduteWithSpam(Integer frequency, Integer delay, String methodName, List<String> user_flags, Object args, Map<String, Object> command_actions) {
        List<String> user_args = (List<String>) args;
        try{
            Map<String, Object> postData = handlePostCommand(user_flags, (ArrayList<String>)command_actions.get("fields"), user_args, true);
            for (int i=0; i<frequency; i++) {
                System.out.println("Request " + (i + 1));
                if(Objects.equals(methodName, "sendPostData")){
                    execCommand(
                            (String)postData.get("methodName"),
                            user_flags,
                            postData.get("finalData")
                    );
                }else{
                    execCommand(methodName, user_flags, args);
                }
                Thread.sleep(delay);
                System.out.println("---Request end---");
                if(CommandActions.mustStopForCode){
                    if (CommandActions.lastHTTPCode == CommandActions.codeToStopFor){
                        break;
                    }
                }
            }
        }catch (Exception e){
            e.printStackTrace();
        }
    }
    private void execCommand(String methodName, List<String> user_flags, Object args) throws IOException {
        user_flags.removeAll(Flags.specialPrefixes);
        try{
            Method method = commandActions.getClass().getMethod(methodName, List.class, Object.class);
            method.invoke(commandActions, user_flags, args);
            if (Commands.processFuture != null) {
                Object results = Commands.processFuture.join();
                Map<String, Object> processResult = (Map<String, Object>) results;
                List<String> resultsFlag = (List<String>) processResult.get("flags");
                processFutureResult(resultsFlag, processResult);
                Commands.processFuture = null;
            }
        }catch (Exception e){
            e.printStackTrace();
        }
    }

    private Map<String, Object> handlePostCommand(List<String> flags, ArrayList<String> fields, List<String> user_args, boolean getResultsOnly) throws IOException {
        Map<String, Object> result = new HashMap<>();
        String specialFlag;
        if (!flags.contains("-x") && !flags.contains("-j")) {
            throw new IllegalArgumentException("Invalid command. Flags must be either -x or -j");
        }
        if (flags.contains("-x") && flags.contains("-j")) {
            throw new IllegalArgumentException("Only one flag is required. Both -x and -j flags found");
        }
        if (flags.contains("-x")) {
            specialFlag = "-x";
        }else if (flags.contains("-j")) {
            specialFlag = "-j";
        }else{
            throw new IllegalArgumentException("Only one flag is required");
        }
        System.out.println("Enter POST data:");
        Map<String, String> postData = new HashMap<>();
        for(String field : fields){
            System.out.print(field + ": ");
            String postValue = scanner.nextLine();
            postData.put(field, postValue);
        }
        Map<String, Object> finalData = new HashMap<>();
        finalData.put("postData", postData);
        finalData.put("url", user_args.getLast());
        finalData.put("specialFlag", specialFlag);
        result.put("methodName", "sendPostData");
        result.put("flags", flags);
        result.put("finalData", finalData);
        if (!getResultsOnly){
            execCommand("sendPostData", flags, finalData);
        }
        return result;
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
//        processCommands("ping "+configs.props.getProperty("url"));
//        processCommands("post -j -r "+configs.props.getProperty("url"));
        processCommands("post -j -spam 2,500 "+configs.props.getProperty("url"));
    }

    public static void printError(String error){
        System.out.println(error);
    }
}
