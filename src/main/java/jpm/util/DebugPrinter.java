package jpm.util;

public class DebugPrinter {
    public enum PrintLevel {
        DEBUG,   // 모든 로그 출력
        INFO,    // 정보 이상 로그만 출력
        RELEASE, // 최소한의 로그만 출력
        NO_PRINT // 출력 X
        ;

    }

    /** 로그 출력 레벨 */
    public static PrintLevel printLevel = PrintLevel.DEBUG;

    /** DEBUG 레벨일 때만 출력 */
    public static void debug(String s) {
        if(printLevel == PrintLevel.DEBUG) System.out.println("- (debug) " + s);
    }

    /** INFO 레벨 이하일 때만 출력 */
    public static void info(String s) {
        if(printLevel == PrintLevel.INFO || printLevel == PrintLevel.DEBUG) System.out.println(s);
    }

    /** 그냥 출력 */
    public static void print(String s) {
        if(printLevel != PrintLevel.NO_PRINT) System.out.println(s);
    }

    // 포맷팅 메소드들
    public static void debug(String format, Object... args) {
        debug(String.format(format, args));
    }

    public static void info(String format, Object... args) {
        info(String.format(format, args));
    }

    public static void print(String format, Object... args) {
        print(String.format(format, args));
    }
}
