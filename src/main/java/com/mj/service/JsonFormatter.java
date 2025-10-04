package com.mj.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

public class JsonFormatter {
    private static final ObjectMapper mapper = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    public static boolean isJson(String input) {
        try {
            mapper.readTree(input);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
    public static String printFormattedJson(String input) {
        try {
            JsonNode json = mapper.readTree(input);
            String formatted = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(json);
            return formatted;
        } catch (Exception e) {
            return input;
        }
    }
}
