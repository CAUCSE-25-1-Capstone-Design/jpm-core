package jpm.core;

import service.MetadataService;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.io.IOException;

public class GradleApiAdaptor implements BuildApiAdaptor {

    private MetadataService metadataService = MetadataService.getInstance();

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
            boolean isRunnable = hasApplicationPlugin();
            if(!isRunnable) {
                System.out.println("Run Fail: application does not exist");
                return false;
            }

            if(mainClass.equals("Optional.empty")) {
                System.out.println("Run Fail: Please input 'jpm set --main=<package.Class>' for runnable project.");
                return false;
            }

            String os = System.getProperty("os.name").toLowerCase();
            boolean isWindows = os.contains("win");
            String gradleCommand = isWindows ? "gradlew.bat" : "./gradlew";
            File gradleFile = new File(gradleCommand);

            if (!gradleFile.exists()) {
                gradleCommand = "gradle";
            } else if (!isWindows && !gradleFile.canExecute()) {
                new ProcessBuilder("chmod", "+x", gradleCommand).inheritIO().start().waitFor();
            }

            StringBuilder commandBuilder = new StringBuilder();
            commandBuilder.append("cmd /c start ");
            commandBuilder.append(gradleCommand).append(" run");
            if (mainClass != null && !mainClass.isEmpty()) {
                commandBuilder.append(" -PmainClass=").append(mainClass);
            }

            if (args != null && !args.isEmpty()) {
                for (String arg : args) {
                    commandBuilder.append(" --args=\"").append(arg).append("\"");
                }
            }

            ProcessBuilder builder = new ProcessBuilder(commandBuilder.toString().split(" "));
            builder.start();

            return true;
        } catch (Exception e) {
            System.err.println("Run Fail: " + e.getMessage());
            return false;
        }
    }

    private boolean hasApplicationPlugin() {
        try {
            File file = new File("build.gradle");
            if (file.exists()) {
                ensureApplicationPlugin(file);
                return true;
            }
        } catch (Exception e) {
            System.err.println("Plugin check failed: " + e.getMessage());
        }
        return false;
    }

    private void ensureApplicationPlugin(File file) throws Exception {
        List<String> lines = new ArrayList<>();
        boolean hasApplication = false;
        boolean pluginBlockFound = false;
        int insertIndex = -1;

        // 1. 파일을 읽으면서 application 플러그인 여부와 plugins 블록 위치 확인
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            int lineNum = 0;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                lines.add(line);

                // application 플러그인 사용 여부
                if (trimmed.startsWith("id 'application'") ||
                        trimmed.startsWith("apply plugin: 'application'") ||
                        trimmed.equals("application")) {
                    hasApplication = true;
                }

                // plugins { 라인 다음 위치 저장
                if (!pluginBlockFound && trimmed.startsWith("plugins {")) {
                    pluginBlockFound = true;
                    insertIndex = lineNum + 1;
                }

                lineNum++;
            }
        }

        // 2. 없으면 plugins { 다음 줄에 추가
        if (!hasApplication && insertIndex != -1) {
            lines.add(insertIndex, "    id 'application'");
            System.out.println("id 'application' 추가됨");

            // 파일에 다시 씀
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
                for (String l : lines) {
                    writer.write(l);
                    writer.newLine();
                }
            }
        } else if (hasApplication) {
            System.out.println("application 플러그인이 이미 포함되어 있음");
        } else {
            System.out.println("plugins { 블록을 찾을 수 없습니다. 수동으로 확인 필요");
        }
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

            ProcessBuilder builder = new ProcessBuilder(gradleCommand, "--version");
            Process process = builder.start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.toLowerCase().startsWith("gradle ")) {
                    return line.trim();  // e.g., "Gradle 8.7"
                }
            }

            process.waitFor();
            return "Unknown";
        } catch (Exception e) {
            System.err.println("Version Detect Fail: " + e.getMessage());
            return null;
        }
    }

//    public boolean setMainClass(String mainClass) {
//        try {
//            Path path = Paths.get("build.gradle");
//            List<String> lines = Files.readAllLines(path);
//            List<String> newLines = new ArrayList<>();
//
//            boolean hasApplicationPlugin = false;
//            boolean inApplicationBlock = false;
//            boolean mainClassSet = false;
//
//            for (int i = 0; i < lines.size(); i++) {
//                String line = lines.get(i).trim();
//
//                // application 플러그인이 있는지 확인
//                if (line.matches("id ['\"]application['\"]")) {
//                    hasApplicationPlugin = true;
//                }
//
//                // application 블록 감지 및 mainClass 교체
//                if (line.startsWith("application {")) {
//                    inApplicationBlock = true;
//                    newLines.add(lines.get(i));
//                    continue;
//                }
//
//                if (inApplicationBlock) {
//                    if (line.startsWith("mainClass")) {
//                        // 기존 mainClass 줄 교체
//                        newLines.add("    mainClass = '" + mainClass + "'");
//                        mainClassSet = true;
//
//                        // 다음 줄 스킵 (기존 mainClass 줄)
//                        while (++i < lines.size() && lines.get(i).trim().startsWith("mainClass")) {}
//                        i--; // 루프가 i++ 되므로 한 줄 되돌리기
//                        continue;
//                    } else if (line.startsWith("}")) {
//                        if (!mainClassSet) {
//                            newLines.add("    mainClass = '" + mainClass + "'");
//                            mainClassSet = true;
//                        }
//                        inApplicationBlock = false;
//                    }
//                }
//
//                newLines.add(lines.get(i));
//            }
//
//            // application 플러그인 없으면 추가
//            if (!hasApplicationPlugin) {
//                int pluginIndex = -1;
//                for (int i = 0; i < newLines.size(); i++) {
//                    if (newLines.get(i).trim().startsWith("plugins {")) {
//                        pluginIndex = i;
//                        break;
//                    }
//                }
//                if (pluginIndex != -1) {
//                    newLines.add(pluginIndex + 1, "    id 'application'");
//                } else {
//                    newLines.add(0, "plugins { id 'application' }");
//                }
//            }
//
//            // application 블록이 없었으면 맨 끝에 추가
//            if (!mainClassSet) {
//                newLines.add("");
//                newLines.add("application {");
//                newLines.add("    mainClass = '" + mainClass + "'");
//                newLines.add("}");
//            }
//
//            // 파일 덮어쓰기
//            Files.write(path, newLines);
//            return true;
//
//        } catch (IOException e) {
//            System.err.println("build.gradle processing error: " + e.getMessage());
//        }
//
//        return false;
//    }

    public boolean setMainClass(String mainClass) {
        try {
            ////////////////// mainClass 파일 경로 탐색 로직 추가 시작
            String fileName = mainClass + ".java";
            Path searchRoot = Paths.get("src/main/java");

            String finalMainClass = mainClass; // 기본값: HelloWorld

            if (Files.exists(searchRoot)) {
                try {
                    Path found = Files.walk(searchRoot)
                            .filter(Files::isRegularFile)
                            .filter(path -> path.getFileName().toString().equals(fileName))
                            .findFirst()
                            .orElse(null);

                    if (found != null) {
                        Path relativePath = searchRoot.relativize(found);
                        finalMainClass = relativePath.toString()
                                .replace(File.separatorChar, '.')
                                .replaceAll("\\.java$", "");
                    } else {
                        System.err.println("Set mainClass Error: " + fileName + " not found under src/main/java"); //////////////////
                        return false; //////////////////
                    }
                } catch (IOException e) {
                    System.err.println("File search error: " + e.getMessage());
                    return false; //////////////////
                }
            } else {
                System.err.println("Set mainClass Error: src/main/java directory not found."); //////////////////
                return false; //////////////////
            }
            ////////////////// mainClass 파일 경로 탐색 로직 추가 끝

            Path path = Paths.get("build.gradle");
            List<String> lines = Files.readAllLines(path);
            List<String> newLines = new ArrayList<>();

            boolean hasApplicationPlugin = false;
            boolean inApplicationBlock = false;
            boolean mainClassSet = false;

            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i).trim();

                // application 플러그인이 있는지 확인
                if (line.matches("id ['\"]application['\"]")) {
                    hasApplicationPlugin = true;
                }

                // application 블록 감지 및 mainClass 교체
                if (line.startsWith("application {")) {
                    inApplicationBlock = true;
                    newLines.add(lines.get(i));
                    continue;
                }

                if (inApplicationBlock) {
                    if (line.startsWith("mainClass")) {
                        newLines.add("    mainClass = '" + finalMainClass + "'"); //////////////////
                        mainClassSet = true;
                        while (++i < lines.size() && lines.get(i).trim().startsWith("mainClass")) {}
                        i--;
                        continue;
                    } else if (line.startsWith("}")) {
                        if (!mainClassSet) {
                            newLines.add("    mainClass = '" + finalMainClass + "'"); //////////////////
                            mainClassSet = true;
                        }
                        inApplicationBlock = false;
                    }
                }

                newLines.add(lines.get(i));
            }

            if (!hasApplicationPlugin) {
                int pluginIndex = -1;
                for (int i = 0; i < newLines.size(); i++) {
                    if (newLines.get(i).trim().startsWith("plugins {")) {
                        pluginIndex = i;
                        break;
                    }
                }
                if (pluginIndex != -1) {
                    newLines.add(pluginIndex + 1, "    id 'application'");
                } else {
                    newLines.add(0, "plugins { id 'application' }");
                }
            }

            if (!mainClassSet) {
                newLines.add("");
                newLines.add("application {");
                newLines.add("    mainClass = '" + finalMainClass + "'"); //////////////////
                newLines.add("}");
            }

            Files.write(path, newLines);
            return true;

        } catch (IOException e) {
            System.err.println("build.gradle processing error: " + e.getMessage());
        }

        return false;
    }
}
