package jpm;

import service.CommandHandler;

public class Main {
    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("available command: install|update|list|delete");
            return;
        }

        CommandHandler handler = new CommandHandler();
        handler.executeCommand(args);

    }
}
