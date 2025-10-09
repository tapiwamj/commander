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
    public static CompletableFuture<Object> processFuture = null;
    private final Scanner scanner = new Scanner(System.in);
    private final Map<String, Object> customCommandRef;
    private Flags flags = new Flags();
    private final CommandResults commandResults = new CommandResults();
    public Commands(Map<String, Object> customCommandRef) {
        this.customCommandRef = (Map<String, Object>) customCommandRef.get("usercommands");
    }

    public void processCommands(String commandQuery) throws IOException, InterruptedException {
        String checkedCommandQuery;
        commandQuery = commandQuery.trim();
        String command;
        boolean reWritten = false;
        Pattern pattern = Pattern.compile("\"([^\"]*)\"|(\\S+)");
        String uncheckedCommand = commandQuery.split(" ")[0];
        if (uncheckedCommand.equals("saveurl")) {
            Config.changeBaseUrl();
            return;
        }
        if (uncheckedCommand.equals("savedbcreds")) {
            Config.modifyDBCreds();
            return;
        }
        if (customCommandRef.containsKey(uncheckedCommand)) {
            Map<String, Object> specificCommandRef = (Map<String, Object>) customCommandRef.get(uncheckedCommand);
            command = (String) specificCommandRef.get("command");
            String rewrittenCommand = commandRewrite(uncheckedCommand);
            if (rewrittenCommand == null) {
                checkedCommandQuery = commandQuery;
            }else{
                reWritten = true;
                checkedCommandQuery = rewrittenCommand;
            }
        }else{
            if (!referenceCommands.commandHandlers.containsKey(uncheckedCommand)) {
                System.err.println("Invalid command: "+uncheckedCommand);
                System.exit(1);
            }
            checkedCommandQuery = commandQuery;
            command = uncheckedCommand;
        }
        Matcher matcher = pattern.matcher(checkedCommandQuery);
        List<String> commandParts = new ArrayList<>();
        while (matcher.find()) {
            if (matcher.group(1) != null) {
                commandParts.add(matcher.group(1));
            } else {
                commandParts.add(matcher.group(2));
            }
        }

        List<String> commandPartsList = commandParts.subList(1, commandParts.size()).stream()
                .map(String::trim)           // trim each element
                .filter(s -> !s.isEmpty())   // optional: remove empty strings
                .distinct()                  // remove duplicates
                .collect(Collectors.toList());
        List<String> userFlags = flags.getFlags(commandPartsList);
        int flagsStopIndex = flags.checkFlags(userFlags, commandPartsList);
        commandConnector(uncheckedCommand, command, commandPartsList, flagsStopIndex, customCommandRef, reWritten);
    }
    private String commandRewrite(String command){
        StringBuilder reWrittenCommand =  new StringBuilder();
        Map<String, Object> specificCommandRef = (Map<String, Object>) customCommandRef.get(command);
        String linkedCommand = (String) specificCommandRef.get("command");
        if (linkedCommand.equals("db")) {
            String sql = (String) specificCommandRef.get("sql");
            reWrittenCommand.append("db")
                    .append(" -query")
                    .append(" ")
                    .append(sql);
            return reWrittenCommand.toString();
        }
        return null;
    }
    public void commandConnector(String userCommand, String commandKey, List<String> commandPartsList, int flagsStopIndex, Map<String, Object> customCommandRef, boolean reWritten) {
        Object args;
        Map<String,Object> tempMap = new HashMap<>();
        if(Objects.equals(commandKey, "post")){
            Map<String, Object> specificCommandRef = (Map<String, Object>)customCommandRef.get(commandKey);
            List<String> fields = List.class.cast(specificCommandRef.get("fields"));
            tempMap.put("fields", fields);
            tempMap.put("flagsStopIndex", flagsStopIndex);
            tempMap.put("commandPartsList", commandPartsList);
            args = tempMap;
            referenceCommands.prePostCommand(args);
        }else{
            tempMap.put("commandPartsList", commandPartsList);
            tempMap.put("flagsStopIndex", flagsStopIndex);
            args = tempMap;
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
        if (Flags.queryFlag || Flags.pQueryFlag){
            Map<String, Object> queryMap = new HashMap<>();
            String flag;
            if (Flags.queryFlag) {
                flag = "-query";
                if (reWritten){
                    Map<String, Object> specificCommandRef = (Map<String, Object>)customCommandRef.get(userCommand);
                    if (specificCommandRef.containsKey("values")) {
                        queryMap.put("values", specificCommandRef.get("values"));
                    }
                }
            }else{
                flag = "-pquery";
                queryMap.put("values", true);
            }
            int index = commandPartsList.indexOf(flag);
            String query = commandPartsList.get(index+1);
            queryMap.put("query", query);
            args = queryMap;
            referenceCommands.commandHandlers.get(commandKey).get("executer").accept(args);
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
        referenceCommands.commandHandlers.get(commandKey).get("executer").accept(args);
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
        processCommands(command);
    }

    public void simulatedTest() throws IOException, InterruptedException {
        System.out.println("Simulated Test");
//        processCommands("ping "+configs.props.getProperty("url"));
//        processCommands("post -j -r "+configs.props.getProperty("url"));
//        processCommands("post -j -spam 2,500 "+configs.props.getProperty("url"));
//        processCommands("hemp "+configs.props.getProperty("url"));
//            processCommands("saveurl");
//        processCommands("getusers");
        processCommands("db -query \"SELECT * FROM users\"");
//                processCommands("db -pquery \"INSERT INTO users (name, password, number) VALUES (?, ?, ?)\"");
    }

    public static void printError(String error){
        System.out.println(error);
    }
}
