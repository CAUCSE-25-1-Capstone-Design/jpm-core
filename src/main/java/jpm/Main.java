package jpm;

public class Main {
    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("명령어를 입력하세요: install|update|list|delete");
            return;
        }

        String command = args[0];
        String packageName = args.length > 1 ? args[1] : null;

        CommandHandler handler = new CommandHandler();

        switch (command) {
            case "install":
                handler.install(packageName);
                break;
            case "update":
                handler.update(packageName);
                break;
            case "list":
                handler.list();
                break;
            case "delete":
                handler.delete(packageName);
                break;
            default:
                System.out.println("알 수 없는 명령어: " + command);
        }
    }
}
