package com.mj.data;

import com.mj.Config;
import com.mj.console.Commands;
import com.mj.repositories.DatabaseConnector;
import com.mj.service.CommandActions;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;

public class ReferenceCommands {
    private final DatabaseConnector connector = new DatabaseConnector();
    private final Scanner scanner = new Scanner(System.in);
    private final Flags flags = new Flags();
    private final CommandActions commandActions = new CommandActions();
    private static Map<String, Object> mapContainer = new HashMap<>();
//    public final Map<String, Consumer<Object>> commandHandlers = new HashMap<>();
    public final Map<String, Map<String, Consumer<Object>>> commandHandlers;
    public ReferenceCommands() {
        commandHandlers = Map.of(
                "ping", Map.of(
                        "executer", this::pingCommand
                ),"post", Map.of(
                        "executer", this::executePostCommand
                ),"db", Map.of(
                        "executer", this::runQuery
                ),"dbtest", Map.of(
                        "executer", this::runDBTest
                )
        );
//        commandHandlers.put("ping", this::pingCommand);
//        commandHandlers.put("post", this::executePostCommand);
//        commandHandlers.put("db", this::runQuery);
    }

    public void pingCommand(Object commandPartsObject) {
        Map comandPartsMap = (Map) commandPartsObject;
        List<String> commandPartsList = List.class.cast(comandPartsMap.get("commandPartsList"));
        int flagsStop = (int) comandPartsMap.get("flagsStopIndex");
        String[] unwantedFlags = {"-j", "x"};
        List<String> userFlags = flags.getFlags(commandPartsList);
        if (Arrays.stream(unwantedFlags)
                .anyMatch(userFlags::contains)){
            System.out.println("Unwanted flags detected");
            System.exit(1);
        }
        String url = url(flagsStop, commandPartsList);
        System.out.println("Pinging: " + url);
        commandActions.startRequest(userFlags, url);
    }

    public String url(int flagsStop, List<String> commandPartsList){
        String baseURL = Config.props.getProperty("url");
        String url;
        if (flagsStop == -1) {
            url = baseURL;
        }else{
            if (flagsStop + 1 >= commandPartsList.size()) {
                url = baseURL;
            } else {
                String path = commandPartsList.get(flagsStop + 1);
                url = path;
            }
        }
        return url;
    }

    public void prePostCommand(Object methodData) {
        Map<String, Object> methodDataMap = (Map<String, Object>) methodData;
        List<String> commandPartsList =  List.class.cast(methodDataMap.get("commandPartsList"));

        int flagsStop = (int) methodDataMap.get("flagsStopIndex");
        String specialFlag;
        List<String> userFlags = flags.getFlags(commandPartsList);
        String url = commandPartsList.getLast();
        if (!userFlags.contains("-x") && !userFlags.contains("-j")) {
            throw new IllegalArgumentException("Invalid command. Flags must be either -x or -j");
        }
        if (userFlags.contains("-x") && userFlags.contains("-j")) {
            throw new IllegalArgumentException("Only one flag is required. Both -x and -j flags found");
        }
        if (userFlags.contains("-x")) {
            specialFlag = "-x";
        }else if (userFlags.contains("-j")) {
            specialFlag = "-j";
        }else{
            throw new IllegalArgumentException("Only one flag is required");
        }
        Map<String, String> postData = new HashMap<>();
        if (methodDataMap.containsKey("fields")) {
            System.out.println("Enter POST data:");
            List<String> fields = List.class.cast(methodDataMap.get("fields"));
            for(String field : fields){
                System.out.print(field + ": ");
                String postValue = scanner.nextLine();
                postData.put(field, postValue);
            }
        }else{
            System.out.println("Enter POST in the format: field1:value1,field2:value2,field3:value3,...:");
            System.out.print("POST data: ");
            String postDataString = scanner.nextLine().trim();
            String[] postDataArr = postDataString.split(",");
            for(String postDataItem : postDataArr){
                String[] postDataItemArr = postDataItem.split(":");
                if (postDataItemArr.length != 2) {
                    System.err.println("Invalid POST data format. Use: field1:value1,field2:value2,field3:value3,...");
                    System.exit(1);
                }
                postData.put(postDataItemArr[0], postDataItemArr[1]);
            }
        }
        Map<String, Object> finalData = new HashMap<>();
        finalData.put("postData", postData);
        finalData.put("url", url);
        finalData.put("specialFlag", specialFlag);
        ReferenceCommands.mapContainer.put("flags", userFlags);
        ReferenceCommands.mapContainer.put("finalData", finalData);
    }
    private void executePostCommand(Object methodData) {
        commandActions.sendPostData((List<String>) ReferenceCommands.mapContainer.get("flags"), ReferenceCommands.mapContainer.get("finalData"));
    }
    private void runQuery(Object query) {
        Map<String, Object> queryMap = (Map<String, Object>) query;
        if (queryMap.containsKey("values") || queryMap.containsKey("runPrepared")) {
            connector.runPreparedQuery((String) queryMap.get("query"), queryMap.get("values"));
        }else{
            connector.runRawQuery((String) queryMap.get("query"));
        }
    }
    private void runDBTest(Object query){
        DatabaseConnector.testConnection();
    }
}
