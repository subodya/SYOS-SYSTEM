package com.syos.infrastructure.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.logging.Logger;
import java.util.logging.Level;

/**
 * Application configuration manager using Singleton pattern
 * Loads configuration from properties files with fallback to defaults
 */
public class AppConfig {
    private static final Logger LOGGER = Logger.getLogger(AppConfig.class.getName());
    private static final String CONFIG_FILE = "/config/application.properties";
    private static AppConfig instance;
    private Properties properties;
    private boolean configLoaded = false;
    
    private AppConfig() {
        loadProperties();
    }
    
    public static synchronized AppConfig getInstance() {
        if (instance == null) {
            instance = new AppConfig();
        }
        return instance;
    }
    
    private void loadProperties() {
        properties = new Properties();
        
        try (InputStream input = AppConfig.class.getResourceAsStream(CONFIG_FILE)) {
            if (input == null) {
                LOGGER.warning("Application properties file not found: " + CONFIG_FILE + ". Using defaults.");
                setDefaultProperties();
                return;
            }
            
            properties.load(input);
            configLoaded = true;
            LOGGER.info("Application configuration loaded successfully from: " + CONFIG_FILE);
            
            // Validate critical properties
            validateConfiguration();
            
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Error loading application properties. Using defaults.", e);
            setDefaultProperties();
        }
    }
    
    private void setDefaultProperties() {
        // Application Info
        properties.setProperty("app.name", "SYOS Point of Sale System");
        properties.setProperty("app.version", "1.0.0");
        properties.setProperty("app.debug", "false");
        properties.setProperty("app.environment", "production");
        
        // Inventory Configuration
        properties.setProperty("inventory.pos.shelf.capacity", "100");
        properties.setProperty("inventory.web.shelf.capacity", "100");
        properties.setProperty("inventory.reorder.threshold", "50");
        properties.setProperty("inventory.expiry.warning.days", "7");
        properties.setProperty("inventory.max.batch.size", "10000");
        
        // Report Configuration
        properties.setProperty("reports.output.directory", "./reports");
        properties.setProperty("reports.date.format", "yyyy-MM-dd HH:mm:ss");
        properties.setProperty("reports.max.results", "1000");
        
        // PDF Configuration
        properties.setProperty("pdf.template.path", "./templates/bill_template.html");
        properties.setProperty("pdf.font.family", "Arial");
        properties.setProperty("pdf.font.size", "12");
        
        // System Configuration
        properties.setProperty("system.max.items.per.transaction", "100");
        properties.setProperty("system.max.daily.transactions", "10000");
        properties.setProperty("system.currency.symbol", "Rs.");
        properties.setProperty("system.currency.code", "LKR");
        
        LOGGER.info("Default application properties set");
    }
    
    private void validateConfiguration() {
        // Validate numeric properties
        validatePositiveInteger("inventory.pos.shelf.capacity");
        validatePositiveInteger("inventory.web.shelf.capacity");
        validatePositiveInteger("inventory.reorder.threshold");
        validatePositiveInteger("inventory.expiry.warning.days");
        
        // Validate directory paths
        String reportsDir = properties.getProperty("reports.output.directory");
        if (reportsDir == null || reportsDir.trim().isEmpty()) {
            properties.setProperty("reports.output.directory", "./reports");
            LOGGER.warning("Invalid reports directory. Using default: ./reports");
        }
        
        LOGGER.info("Configuration validation completed");
    }
    
    private void validatePositiveInteger(String key) {
        try {
            int value = Integer.parseInt(properties.getProperty(key, "0"));
            if (value <= 0) {
                LOGGER.warning("Invalid value for " + key + ": " + value + ". Using default.");
                properties.setProperty(key, "50"); // Default fallback
            }
        } catch (NumberFormatException e) {
            LOGGER.warning("Invalid number format for " + key + ". Using default.");
            properties.setProperty(key, "50");
        }
    }
    
    // Application Properties
    public String getAppName() {
        return properties.getProperty("app.name", "SYOS Point of Sale System");
    }
    
    public String getAppVersion() {
        return properties.getProperty("app.version", "1.0.0");
    }
    
    public boolean isDebugMode() {
        return Boolean.parseBoolean(properties.getProperty("app.debug", "false"));
    }
    
    public String getEnvironment() {
        return properties.getProperty("app.environment", "production");
    }
    
    // Inventory Properties
    public int getPosShelfCapacity() {
        return getIntProperty("inventory.pos.shelf.capacity", 100);
    }
    
    public int getWebShelfCapacity() {
        return getIntProperty("inventory.web.shelf.capacity", 100);
    }
    
    public int getReorderThreshold() {
        return getIntProperty("inventory.reorder.threshold", 50);
    }
    
    public int getExpiryWarningDays() {
        return getIntProperty("inventory.expiry.warning.days", 7);
    }
    
    public int getMaxBatchSize() {
        return getIntProperty("inventory.max.batch.size", 10000);
    }
    
    // Report Properties
    public String getReportsDirectory() {
        return properties.getProperty("reports.output.directory", "./reports");
    }
    
    public String getDateFormat() {
        return properties.getProperty("reports.date.format", "yyyy-MM-dd HH:mm:ss");
    }
    
    public int getMaxReportResults() {
        return getIntProperty("reports.max.results", 1000);
    }
    
    // PDF Properties
    public String getPdfTemplatePath() {
        return properties.getProperty("pdf.template.path", "./templates/bill_template.html");
    }
    
    public String getPdfFontFamily() {
        return properties.getProperty("pdf.font.family", "Arial");
    }
    
    public int getPdfFontSize() {
        return getIntProperty("pdf.font.size", 12);
    }
    
    // System Properties
    public int getMaxItemsPerTransaction() {
        return getIntProperty("system.max.items.per.transaction", 100);
    }
    
    public int getMaxDailyTransactions() {
        return getIntProperty("system.max.daily.transactions", 10000);
    }
    
    public String getCurrencySymbol() {
        return properties.getProperty("system.currency.symbol", "Rs.");
    }
    
    public String getCurrencyCode() {
        return properties.getProperty("system.currency.code", "LKR");
    }
    
    // Helper Methods
    private int getIntProperty(String key, int defaultValue) {
        try {
            return Integer.parseInt(properties.getProperty(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            LOGGER.warning("Invalid integer value for " + key + ". Using default: " + defaultValue);
            return defaultValue;
        }
    }
    
    public boolean isConfigurationLoaded() {
        return configLoaded;
    }
    
    public void reloadConfiguration() {
        LOGGER.info("Reloading application configuration...");
        loadProperties();
    }
    
    // For testing and development
    public void setProperty(String key, String value) {
        if (isDebugMode()) {
            properties.setProperty(key, value);
            LOGGER.info("Property updated: " + key + " = " + value);
        } else {
            LOGGER.warning("Attempted to modify configuration in production mode");
        }
    }
}