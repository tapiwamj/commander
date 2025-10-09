package com.mj.repositories;

import com.github.freva.asciitable.AsciiTable;
import com.mj.console.Commands;
import com.mj.service.StopWatch;

import java.sql.*;
import java.util.*;

public class DatabaseConnector {
    private final StopWatch stopWatch = new StopWatch();
    private static final String URL = "jdbc:mysql://localhost:3306/afakedb";
    private static final String USER = "root";
    private static final String PASSWORD = "";
    public static Connection connection = null;


    public static void testConnection() {
        try (Connection connection = DriverManager.getConnection(URL, USER, PASSWORD)) {
            if (connection != null) {
                System.out.println("Connected to the database!");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void runPreparedQuery(String query, Object values) {
        System.out.println("Running query: " + query);

        String[] queryPieces = query.split(" ");
        String command = queryPieces[0];
        try(Connection connection = DriverManager.getConnection(URL, USER, PASSWORD);
        PreparedStatement ps = connection.prepareStatement(query);
        Scanner scanner = new Scanner(System.in);){
            try{
                List<String> valuesList = List.class.cast(values);
                for (int i = 1; i <= valuesList.size(); i++) {
                    System.out.print(valuesList.get(i-1) + ": ");
                    String val = scanner.nextLine();
                    ps.setString(i,val);
                }
            }catch(Exception e){
                int i = 1;
                System.out.println("Enter values for the supplied prepared query.");
                System.out.println("Type the value and hit enter.");
                while (true){
                    System.out.print("Enter value "+i+". (Hit enter without value to run the query): ");
                    String val = scanner.nextLine();
                    if (val.isEmpty()){
                        break;
                    }else{
                        ps.setString(i,val);
                    }
                    i++;
                }
            }

            stopWatch.start();
            if (command.equals("SELECT")) {
                try (ResultSet resultSet = ps.executeQuery()) {
                    ResultSetMetaData metaData = resultSet.getMetaData();
                    printGeneralResults();
                    printSelectResults(metaData, resultSet);
                }
            } else if (command.equals("INSERT") || command.equals("UPDATE") || command.equals("DELETE")) {
                int affectedRows = ps.executeUpdate();
                printGeneralResults();
                printOtherResults(command, affectedRows);
            } else {
                ps.execute();
                printGeneralResults();
            }
        } catch (Exception e){
            e.printStackTrace();
        }
    }
    public void runRawQuery(String query){
        System.out.println("Running query: " + query);
        String[] queryPieces = query.split(" ");
        String command = queryPieces[0];
        stopWatch.start();
        try (Connection connection = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement statement = connection.createStatement();) {
            if (command.equals("SELECT")) {
                try (ResultSet resultSet = statement.executeQuery(query)) {
                    ResultSetMetaData metaData = resultSet.getMetaData();
                    printGeneralResults();
                    printSelectResults(metaData, resultSet);
                }
            } else if (command.equals("INSERT") || command.equals("UPDATE") || command.equals("DELETE")) {
                int affectedRows = statement.executeUpdate(query);
                printGeneralResults();
                printOtherResults(command, affectedRows);
            } else {
                statement.execute(query);
                printGeneralResults();
            }
        }  catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void printSelectResults(ResultSetMetaData metaData, ResultSet resultSet) throws SQLException {
        int columnCount = metaData.getColumnCount();
        String[] headers = new String[columnCount];
        for (int i = 1; i <= columnCount; i++) {
            headers[i - 1] = metaData.getColumnName(i);
        }
        // Collect all rows
        List<String[]> rows = new ArrayList<>();
        while (resultSet.next()) {
            String[] row = new String[columnCount];
            for (int i = 1; i <= columnCount; i++) {
                Object value = resultSet.getObject(i);
                row[i - 1] = (value == null) ? "NULL" : value.toString();
            }
            rows.add(row);
        }
        System.out.println("Columns: " + columnCount);
        System.out.println("Rows: " + rows.size());
        String[][] data = rows.toArray(new String[0][]);
        String table = AsciiTable.getTable(headers, data);
        System.out.println(table);
    }

    private void printGeneralResults() {
        stopWatch.stop();
        System.out.println("SQL query complete.");
        System.out.println("Time taken: " + stopWatch.getElapsedTimeMillis() +"ms");
    }

    private void printOtherResults(String command, int affectedRows) {
        System.out.printf("%s query executed successfully. Rows affected: %d%n", command, affectedRows);
        System.out.println("SQL query complete.");
        System.out.println("Time taken: " + stopWatch.getElapsedTimeMillis() +"s");
    }

}
