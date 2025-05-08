package jpm.core;

import jpm.entity.ProjectMetadata;
import jpm.enums.BuildToolType;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.InputStreamReader;
import java.util.List;
import java.util.Map;

public class GradleApiAdaptor implements BuildApiAdaptor {
    /**
     * 프로젝트 빌드 실행
     *
     * @param options         빌드 옵션 (예: skip tests, verbose 등)
     * @return 빌드 성공 여부
     */
    @Override
    public boolean build(Map<String, String> options) {

        try {
            // gradlew 파일 존재 여부 확인
            String os = System.getProperty("os.name").toLowerCase();
            boolean isWindows = os.contains("win");
            String gradleCommand;

            // Windows: gradlew.bat, UNIX 계열: gradlew
            if (isWindows) {
                gradleCommand = "gradlew.bat";  // Windows에서 gradlew.bat 사용
            } else {
                gradleCommand = "./gradlew";  // macOS/Linux에서 gradlew 사용
            }

            File gradleFile = new File(gradleCommand);

            // Gradle wrapper 파일이 없다면 시스템 gradle을 사용
            if (!gradleFile.exists()) {
                System.out.println("Gradle wrapper not found. Using system gradle instead.");
                gradleCommand = "gradle";
            } else if (!isWindows) {
                // macOS / Linux: gradlew 파일에 실행 권한이 없다면 실행 권한 부여
                if (!gradleFile.canExecute()) {
                    ProcessBuilder chmodBuilder = new ProcessBuilder("chmod", "+x", gradleCommand);
                    chmodBuilder.inheritIO().start().waitFor();
                }
            }

            // 빌드 명령어 생성
            String command = gradleCommand + " build";

            // 옵션 처리
            if (options != null) {
                if ("true".equalsIgnoreCase(options.get("skipTests"))) {
                    command += " -x test";
                }
                if ("true".equalsIgnoreCase(options.get("verbose"))) {
                    command += " --info";
                }
            }

            // Gradle 빌드 명령어 실행
            ProcessBuilder builder = new ProcessBuilder(command.split(" "));
            builder.inheritIO();  // 콘솔 출력 보이게 설정

            Process process = builder.start();
            int exitCode = process.waitFor();

            // 빌드 결과 확인
            return exitCode == 0;

        } catch (Exception e) {
            System.err.println("Build Fail: " + e.getMessage());
            return false;
        }
    }


    /**
     * 프로젝트 테스트 실행
     *
     * @param options         테스트 옵션 (예: 특정 테스트만 실행, 태그 등)
     * @return 테스트 성공 여부
     */
    @Override
    public boolean test(Map<String, String> options) {
        try {
            String os = System.getProperty("os.name").toLowerCase();
            boolean isWindows = os.contains("win");
            String gradleCommand = isWindows ? "gradlew.bat" : "./gradlew";
            File gradleFile = new File(gradleCommand);

            if (!gradleFile.exists()) {
                gradleCommand = "gradle";
            } else if (!isWindows && !gradleFile.canExecute()) {
                new ProcessBuilder("chmod", "+x", gradleCommand).inheritIO().start().waitFor();
            }

            String command = gradleCommand + " test";
            if (options != null && "true".equalsIgnoreCase(options.get("verbose"))) {
                command += " --info";
            }

            ProcessBuilder builder = new ProcessBuilder(command.split(" "));
            builder.inheritIO();
            Process process = builder.start();
            int exitCode = process.waitFor();

            return exitCode == 0;
        } catch (Exception e) {
            System.err.println("Test Fail: " + e.getMessage());
            return false;
        }
    }

    /**
     * 프로젝트 애플리케이션 실행
     *
     * @param mainClass       실행할 메인 클래스 (null이면 자동 탐지)
     * @param args            실행 인자
     * @return 실행 성공 여부
     */
    @Override
    public boolean run(String mainClass, List<String> args) {
        try {
            String os = System.getProperty("os.name").toLowerCase();
            boolean isWindows = os.contains("win");
            String gradleCommand = isWindows ? "gradlew.bat" : "./gradlew";
            File gradleFile = new File(gradleCommand);

            if (!gradleFile.exists()) {
                gradleCommand = "gradle";
            } else if (!isWindows && !gradleFile.canExecute()) {
                new ProcessBuilder("chmod", "+x", gradleCommand).inheritIO().start().waitFor();
            }

            StringBuilder commandBuilder = new StringBuilder(gradleCommand + " run");
            if (mainClass != null && !mainClass.isEmpty()) {
                commandBuilder.append(" -PmainClass=").append(mainClass);
            }

            if (args != null && !args.isEmpty()) {
                for (String arg : args) {
                    commandBuilder.append(" --args=\"").append(arg).append("\"");
                }
            }

            ProcessBuilder builder = new ProcessBuilder(commandBuilder.toString().split(" "));
            builder.inheritIO();
            Process process = builder.start();
            int exitCode = process.waitFor();

            return exitCode == 0;
        } catch (Exception e) {
            System.err.println("Run Fail: " + e.getMessage());
            return false;
        }
    }

    private boolean hasApplicationPlugin() {
        try {
            File groovyFile = new File("build.gradle");
            File kotlinFile = new File("build.gradle.kts");
            if (groovyFile.exists()) {
                return containsApplicationPlugin(groovyFile);
            }
            else if (kotlinFile.exists()) {
                return containsApplicationPlugin(kotlinFile);
            }
        } catch (Exception e) {
            System.err.println("Plugin check failed: " + e.getMessage());
        }
        return false;
    }

    private boolean containsApplicationPlugin(File file) throws Exception {
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("id 'application'") || line.startsWith("apply plugin: 'application'") || line.startsWith("application") || line.startsWith("apply(plugin = \"application\")")) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 프로젝트 생성물 정리
     *
     * @return 클린 성공 여부
     */
    @Override
    public boolean clean() {
        try {
            String os = System.getProperty("os.name").toLowerCase();
            boolean isWindows = os.contains("win");
            String gradleCommand = isWindows ? "gradlew.bat" : "./gradlew";
            File gradleFile = new File(gradleCommand);

            if (!gradleFile.exists()) {
                gradleCommand = "gradle";
            } else if (!isWindows && !gradleFile.canExecute()) {
                new ProcessBuilder("chmod", "+x", gradleCommand).inheritIO().start().waitFor();
            }

            String command = gradleCommand + " clean";

            ProcessBuilder builder = new ProcessBuilder(command.split(" "));
            builder.inheritIO();
            Process process = builder.start();
            int exitCode = process.waitFor();

            return exitCode == 0;
        } catch (Exception e) {
            System.err.println("Clean Fail: " + e.getMessage());
            return false;
        }
    }

    /**
     * 프로젝트가 사용 중인 하위 빌드 도구 버전 조회
     *
     * @return 빌드 도구 버전 정보
     */
    @Override
    public String getToolVersion() {
        return null;
    }

}
