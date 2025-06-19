package dependencyManager;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/**
 * 25-06-19 코드 정리 완료
 */

public class GradleDependencyManager implements DependencyManagementApi {
    private static final String GRADLE_FILE = "build.gradle";
    private static final Path GRADLE_PATH = Paths.get(GRADLE_FILE);

    public void addDependency(String pkg, String version) {
        try {
            List<String> lines = Files.readAllLines(GRADLE_PATH);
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
                Files.write(GRADLE_PATH, newLines);
                System.out.println("Install Success: " + pkg + ":" + version);
            } else {
                System.out.println("Install Fail: package already exist.");
            }

        } catch (IOException e) {
            System.out.println("build.gradle processing error: " + e.getMessage());
        }
    }

    public void updateDependency(String pkg, String version) {
        try {
            List<String> lines = Files.readAllLines(GRADLE_PATH);
            Pattern pattern = Pattern.compile("(['\"])(" + Pattern.quote(pkg) + ")(?::(.+?))?\\1");

            List<String> newLines = new ArrayList<>();
            boolean found = false;

            for (String line : lines) {
                Matcher matcher = pattern.matcher(line);
                if (matcher.find()) {
                    String currentVersion = matcher.group(3);
                    if (currentVersion != null && currentVersion.equals(version)) {
                        System.out.println("Update Fail: already latest version");
                        return;
                    }
                    String newLine = matcher.replaceAll("'" + pkg + ":" + version + "'");
                    newLines.add(newLine);
                    found = true;
                } else {
                    newLines.add(line);
                }
            }

            if (found) {
                Files.write(GRADLE_PATH, newLines);
                System.out.println("Update Success: " + pkg + ":" + version);
            } else {
                System.out.println("Update Fail: package to update not found.");
            }

        } catch (IOException e) {
            System.err.println("build.gradle processing error: " + e.getMessage());
        }
    }

    public void removeDependency(String pkg) {
        try {
            List<String> lines = Files.readAllLines(GRADLE_PATH);
            Pattern pattern = Pattern.compile(".*" + Pattern.quote(pkg) + ".*");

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
                Files.write(GRADLE_PATH, newLines);
                System.out.println("Delete Success: " + pkg);
            } else {
                System.out.println("Delete Fail: package to remove not found.");
            }

        } catch (IOException e) {
            System.err.println("build.gradle processing error: " + e.getMessage());
        }
    }

    public void listDependencies() {
        try {
            List<String> lines = Files.readAllLines(GRADLE_PATH);
            System.out.println("=== Current dependencies ===");
            for (String line : lines) {
                if (line.trim().startsWith("implementation")) {
                    System.out.println(" - " + line.trim());
                }
            }
        } catch (IOException e) {
            System.err.println("build.gradle read error: " + e.getMessage());
        }
    }

    public void refreshDependencies() {
        try {
            String os = System.getProperty("os.name").toLowerCase();
            boolean isWindows = os.contains("win");

            String gradleCommand = isWindows ? "gradlew.bat" : "./gradlew";
            File gradleFile = new File(gradleCommand);

            if (!gradleFile.exists()) {
                System.out.println("Gradle wrapper not found. Using system gradle instead.");
                gradleCommand = "gradle";
            } else if (!isWindows) {
                // macOS / Linux: grant execute permission
                ProcessBuilder chmodBuilder = new ProcessBuilder("chmod", "+x", gradleCommand);
                chmodBuilder.inheritIO().start().waitFor();
            }

            ProcessBuilder builder = new ProcessBuilder(gradleCommand, "dependencies", "--refresh-dependencies");

            builder.start();

            System.out.println("Dependencies refreshed successfully.");
        } catch (Exception e) {
            System.err.println("Dependency refresh error: " + e.getMessage());
        }
    }
}
