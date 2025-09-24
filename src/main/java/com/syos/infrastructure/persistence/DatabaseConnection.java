package com.syos.infrastructure.persistence;

import com.syos.infrastructure.config.DatabaseConfig;
import java.sql.*;
import java.util.logging.Logger;
import java.util.logging.Level;

public class DatabaseConnection {
    private static final Logger LOGGER = Logger.getLogger(DatabaseConnection.class.getName());
    private static DatabaseConnection instance;
    private Connection connection;
    private final DatabaseConfig config;
    
    private DatabaseConnection() throws SQLException {
        this.config = DatabaseConfig.getInstance();
        initializeConnection();
    }
    
    private void initializeConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            
            String url = config.getDatabaseUrl();
            String username = config.getUsername();
            String password = config.getPassword();
            
            LOGGER.info("Connecting to database: " + url);
            
            this.connection = DriverManager.getConnection(url, username, password);
            this.connection.setAutoCommit(true);
            
            LOGGER.info("Database connection established successfully");
            
        } catch (ClassNotFoundException ex) {
            LOGGER.log(Level.SEVERE, "MySQL JDBC Driver not found", ex);
            throw new SQLException("Database Driver not found", ex);
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed to connect to database", ex);
            throw ex;
        }
    }
    
    public static synchronized DatabaseConnection getInstance() throws SQLException {
        if (instance == null || instance.connection.isClosed()) {
            instance = new DatabaseConnection();
        }
        return instance;
    }
    
    public Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            initializeConnection();
        }
        return connection;
    }
    
    public void closeConnection() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.close();
            LOGGER.info("Database connection closed");
        }
    }
    
    public boolean isConnected() {
        try {
            return connection != null && !connection.isClosed() && connection.isValid(5);
        } catch (SQLException e) {
            return false;
        }
    }
}