package com.syos.infrastructure.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class DatabaseConfig {
    private static final String CONFIG_FILE = "/config/database.properties";
    private static DatabaseConfig instance;
    private Properties properties;
    
    private DatabaseConfig() {
        loadProperties();
    }
    
    public static synchronized DatabaseConfig getInstance() {
        if (instance == null) {
            instance = new DatabaseConfig();
        }
        return instance;
    }
    
    private void loadProperties() {
        properties = new Properties();
        try (InputStream input = DatabaseConfig.class.getResourceAsStream(CONFIG_FILE)) {
            if (input == null) {
                // Fallback to default values
                setDefaultProperties();
                return;
            }
            properties.load(input);
        } catch (IOException e) {
            System.err.println("Warning: Could not load database properties, using defaults");
            setDefaultProperties();
        }
    }
    
    private void setDefaultProperties() {
        properties.setProperty("primary.db.url", "jdbc:mysql://localhost:3306/syos_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        properties.setProperty("primary.db.username", "root");
        properties.setProperty("primary.db.password", "");
        properties.setProperty("primary.db.maxConnections", "20");
        properties.setProperty("primary.db.connectionTimeout", "5000");
    }
    
    public String getDatabaseUrl() {
        return properties.getProperty("primary.db.url");
    }
    
    public String getUsername() {
        return properties.getProperty("primary.db.username");
    }
    
    public String getPassword() {
        return properties.getProperty("primary.db.password");
    }
    
    public int getMaxConnections() {
        return Integer.parseInt(properties.getProperty("primary.db.maxConnections", "20"));
    }
    
    public int getConnectionTimeout() {
        return Integer.parseInt(properties.getProperty("primary.db.connectionTimeout", "5000"));
    }
}