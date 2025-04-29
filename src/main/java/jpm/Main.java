package jpm;

import service.CommandHandler;

public class Main {
    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("명령어를 입력하세요: install|update|list|delete");
            return;
        }

        CommandHandler handler = new CommandHandler();
        handler.executeCommand(args);

    }
}
