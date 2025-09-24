package com.syos.application.commands;

import java.util.Stack;
import java.util.ArrayList;
import java.util.List;

public class CommandInvoker {
    private final Stack<Command> commandHistory = new Stack<>();
    private final Stack<Command> undoHistory = new Stack<>();
    private final List<CommandExecutionListener> listeners = new ArrayList<>();
    
    public interface CommandExecutionListener {
        void onCommandExecuted(Command command);
        void onCommandUndone(Command command);
        void onCommandFailed(Command command, Exception exception);
    }
    
    public void execute(Command command) {
        try {
            command.execute();
            commandHistory.push(command);
            undoHistory.clear(); // Clear redo history when new command is executed
            
            notifyCommandExecuted(command);
            
        } catch (Exception e) {
            notifyCommandFailed(command, e);
            throw new RuntimeException("Command execution failed", e);
        }
    }
    
    public boolean canUndo() {
        return !commandHistory.isEmpty();
    }
    
    public void undo() {
        if (!canUndo()) {
            throw new IllegalStateException("No commands to undo");
        }
        
        Command command = commandHistory.pop();
        try {
            command.undo();
            undoHistory.push(command);
            notifyCommandUndone(command);
        } catch (Exception e) {
            commandHistory.push(command); // Put it back if undo fails
            throw new RuntimeException("Command undo failed", e);
        }
    }
    
    public boolean canRedo() {
        return !undoHistory.isEmpty();
    }
    
    public void redo() {
        if (!canRedo()) {
            throw new IllegalStateException("No commands to redo");
        }
        
        Command command = undoHistory.pop();
        execute(command);
    }
    
    public void clearHistory() {
        commandHistory.clear();
        undoHistory.clear();
    }
    
    public int getHistorySize() {
        return commandHistory.size();
    }
    
    public void addListener(CommandExecutionListener listener) {
        listeners.add(listener);
    }
    
    public void removeListener(CommandExecutionListener listener) {
        listeners.remove(listener);
    }
    
    private void notifyCommandExecuted(Command command) {
        for (CommandExecutionListener listener : listeners) {
            try {
                listener.onCommandExecuted(command);
            } catch (Exception e) {
                System.err.println("Listener notification failed: " + e.getMessage());
            }
        }
    }
    
    private void notifyCommandUndone(Command command) {
        for (CommandExecutionListener listener : listeners) {
            try {
                listener.onCommandUndone(command);
            } catch (Exception e) {
                System.err.println("Listener notification failed: " + e.getMessage());
            }
        }
    }
    
    private void notifyCommandFailed(Command command, Exception exception) {
        for (CommandExecutionListener listener : listeners) {
            try {
                listener.onCommandFailed(command, exception);
            } catch (Exception e) {
                System.err.println("Listener notification failed: " + e.getMessage());
            }
        }
    }
}