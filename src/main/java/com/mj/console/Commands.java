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
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class Commands {
    private final String[] loadingCharacters = {"|", "/", "-", "\\"};
    private final Config configs = new Config();
    public static CompletableFuture<Object> processFuture = null;
    private final Scanner scanner = new Scanner(System.in);
    private final Map<String, Object> commandsMap;
    private Flags flags = new Flags();
    private final CommandActions commandActions = new CommandActions();
    private final CommandResults commandResults = new CommandResults();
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
        List<String> commandPartsList = Arrays.stream(commandOptionsString)
                .map(String::trim)           // trim each element
                .filter(s -> !s.isEmpty())   // optional: remove empty strings
                .distinct()                  // remove duplicates
                .collect(Collectors.toList());
        Map<String, Object> command_actions = (Map<String, Object>) commandsMap.get(given_command);
        List<String> user_flags = new ArrayList<>(
                commandPartsList.stream().filter(s -> s.startsWith("-")).toList()
        );
        List<String> user_args = commandPartsList.stream().filter(s -> !s.startsWith("-")).toList();
        flags.checkFlags(user_flags, commandPartsList);
        String methodName = (String) command_actions.get("method");
        preExecution(methodName, user_flags, user_args, commandPartsList, command_actions);
    }
    private void preExecution(String methodName, List<String> user_flags, Object args, List<String> commandPartsList,  Map<String, Object> command_actions) {
        List<String> user_args = (List<String>)args;
        if (flags.specialFlagPresent){
            if (flags.spamPresent){
                int stopatcode = 0;
                int index = commandPartsList.indexOf("-spam");
                String flagArgs = commandPartsList.get(index+1);
                String[] parts = flagArgs.split(",");
                Integer frequency = Integer.parseInt(parts[0]);
                Integer delay = Integer.parseInt(parts[1]);
                if (flags.stopAtCodePresent){
                    int sacIndex = commandPartsList.indexOf("-stopatcode");
                    String sacArgs = commandPartsList.get(sacIndex+1);
                    stopatcode = Integer.parseInt(sacArgs);
                    CommandActions.codeToStopFor = stopatcode;
                }
                executeWithSpam(frequency, delay, methodName, user_flags, args, command_actions);
            }
        }else{
            try{
                if(Objects.equals(methodName, "sendPostData")){
                    handlePostCommand(user_flags, (ArrayList<String>)command_actions.get("fields"), user_args, false);
                }else{
                    execCommand(methodName, user_flags, user_args);
                }
            }catch(Exception e){
                e.printStackTrace();
            }
        }
    }
    private void executeWithSpam(Integer frequency, Integer delay, String methodName, List<String> user_flags, Object args,  Map<String, Object> command_actions) {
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
        processCommands("ping -H "+configs.props.getProperty("url"));
//        processCommands("post -j -r "+configs.props.getProperty("url"));
//        processCommands("post -j -spam 10,500 "+configs.props.getProperty("url"));
    }

    public static void printError(String error){
        System.out.println(error);
    }
}
