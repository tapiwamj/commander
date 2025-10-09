package com.mj;

import java.io.*;
import java.util.Properties;
import java.util.Scanner;

public class Config {
    public static final Properties props = new Properties();
    private static File configFile;

    public static void init() {
        Config.configFile = new File("src/main/java/com/mj/userdata/config.properties");
        try {
            try (InputStream input = new FileInputStream(configFile)) {
                props.load(input);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to load configuration", e);
        }
    }
    public Config() {
        // This points to a writable config.properties file beside the JAR or in your project root
        configFile = new File("src/main/java/com/mj/userdata/config.properties");

        try {
            try (InputStream input = new FileInputStream(configFile)) {
                props.load(input);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to load configuration", e);
        }
    }

    public static void changeBaseUrl() {
        Scanner scanner = new Scanner(System.in);
        if (!props.containsKey("url")) {
            System.out.print("Enter base URL: ");
        }else{
            System.out.print("Existing base URL: " + props.getProperty("url") + "\nEnter new base URL: ");
        }
        String newUrl = scanner.nextLine();
        props.setProperty("url", newUrl);
        Config.saveProperty(); // persist change immediately
    }
    public static void modifyDBCreds() {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Enter base URL: ");
        String dbURL = scanner.nextLine();
        System.out.print("Enter username: ");
        String dbUSERNAME = scanner.nextLine();
        System.out.print("Enter password: ");
        String dbPASSWORD = scanner.nextLine();
        props.setProperty("db.url", dbURL);
        props.setProperty("db.username", dbUSERNAME);
        props.setProperty("db.password", dbPASSWORD);
        Config.saveProperty();
    }
    private static void saveProperty() {
        try (FileOutputStream out = new FileOutputStream(configFile)) {
            System.out.println("Config updated");
            props.store(out, "Config updated");
        } catch (Exception e) {
            throw new RuntimeException("Failed to save configuration", e);
        }
    }
}
