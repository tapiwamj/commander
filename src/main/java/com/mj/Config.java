package com.mj;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class Config {
    public final Properties props = new Properties();
    public Config() {

        try{
            try (InputStream input = Config.class.getClassLoader().getResourceAsStream("config.properties")) {
                props.load(input);
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

}
