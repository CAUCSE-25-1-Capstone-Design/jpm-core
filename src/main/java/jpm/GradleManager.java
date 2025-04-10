package jpm;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class GradleManager {
    private static final String GRADLE_FILE = "build.gradle";

    public void addDependency(String pkg, String version) {
        try {
            List<String> lines = Files.readAllLines(Paths.get(GRADLE_FILE));
            boolean inDependencies = false;
            boolean alreadyExists = false;

            List<String> newLines = new ArrayList<>();
            for (String line : lines) {
                if (line.contains(pkg)) {
                    alreadyExists = true;
                    break;
                }

                newLines.add(line);
                if (line.trim().equals("dependencies {")) {
                    newLines.add("    implementation '" + pkg + ":" + version + "'");
                    inDependencies = true;
                }

                if (inDependencies && line.trim().equals("}")) {
                    inDependencies = false;
                }
            }

            if (!alreadyExists) {
                Files.write(Paths.get(GRADLE_FILE), newLines);
                System.out.println("패키지가 추가되었습니다: " + pkg + ":" + version);
            } else {
                System.out.println("이미 존재하는 패키지입니다.");
            }

        } catch (IOException e) {
            System.err.println("build.gradle 처리 오류: " + e.getMessage());
        }
    }

    public void updateDependency(String pkg, String version) {
        try {
            List<String> lines = Files.readAllLines(Paths.get(GRADLE_FILE));
            Pattern pattern = Pattern.compile("(['\"])" + Pattern.quote(pkg) + ":(.+?)\\1");

            List<String> newLines = new ArrayList<>();
            boolean found = false;

            for (String line : lines) {
                Matcher matcher = pattern.matcher(line);
                if (matcher.find()) {
                    String newLine = line.replaceAll(pkg + ":.+?(['\"])", pkg + ":" + version + "$1");
                    newLines.add(newLine);
                    found = true;
                } else {
                    newLines.add(line);
                }
            }

            if (found) {
                Files.write(Paths.get(GRADLE_FILE), newLines);
                System.out.println("패키지가 업데이트되었습니다: " + pkg + ":" + version);
            } else {
                System.out.println("업데이트할 패키지를 찾을 수 없습니다.");
            }

        } catch (IOException e) {
            System.err.println("build.gradle 처리 오류: " + e.getMessage());
        }
    }

    public void removeDependency(String pkg) {
        try {
            List<String> lines = Files.readAllLines(Paths.get(GRADLE_FILE));
            Pattern pattern = Pattern.compile(".*" + Pattern.quote(pkg) + ":.*");

            List<String> newLines = new ArrayList<>();
            boolean removed = false;

            for (String line : lines) {
                if (pattern.matcher(line).find()) {
                    removed = true;
                } else {
                    newLines.add(line);
                }
            }

            if (removed) {
                Files.write(Paths.get(GRADLE_FILE), newLines);
                System.out.println("패키지가 삭제되었습니다: " + pkg);
            } else {
                System.out.println("삭제할 패키지를 찾을 수 없습니다.");
            }

        } catch (IOException e) {
            System.err.println("build.gradle 처리 오류: " + e.getMessage());
        }
    }

    public void listDependencies() {
        try {
            List<String> lines = Files.readAllLines(Paths.get(GRADLE_FILE));
            System.out.println("=== 현재 설정된 패키지 목록 ===");
            for (String line : lines) {
                if (line.trim().startsWith("implementation")) {
                    System.out.println(" - " + line.trim());
                }
            }
        } catch (IOException e) {
            System.err.println("build.gradle 읽기 오류: " + e.getMessage());
        }
    }

    public void refreshDependencies() {
        try {
            String gradleCommand;
            if (System.getProperty("os.name").toLowerCase().contains("win")) {
                gradleCommand = "gradlew.bat";
            } else {
                gradleCommand = "./gradlew";
            }

            File gradleFile = new File(gradleCommand);
            if (!gradleFile.exists()) {
                System.err.println("Gradle wrapper(" + gradleCommand + ") 파일이 없습니다.");
                return;
            }

            // --refresh-dependencies만 실행하면 캐시 초기화됨
            ProcessBuilder builder = new ProcessBuilder(gradleCommand, "build", "--refresh-dependencies");
            builder.redirectOutput(ProcessBuilder.Redirect.DISCARD); // 출력 숨김
            builder.redirectError(ProcessBuilder.Redirect.DISCARD);  // 에러도 숨김

            Process process = builder.start();
            int exitCode = process.waitFor();

            if (exitCode == 0) {
                System.out.println("의존성 로드 완료");
            } else {
                System.err.println("의존성 로드 실패 (코드 " + exitCode + ")");
            }
        } catch (Exception e) {
            System.err.println("의존성 로드 실행 오류: " + e.getMessage());
        }
    }


}
