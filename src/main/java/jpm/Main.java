package jpm;

import service.CommandHandler;

public class Main {
    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("invalid command. please input valid command(ex: install).");
            return;
        }

        CommandHandler handler = new CommandHandler();
        handler.executeCommand(args);

    }
}
