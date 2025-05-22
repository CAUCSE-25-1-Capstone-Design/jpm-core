package dependencyManager;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class GradleDependencyManager implements DependencyManagementApi {
    private static final String GRADLE_FILE = "build.gradle";

    public void addDependency(String[] pkgs, String[] versions) { ///////////////////
        try {
            List<String> lines = Files.readAllLines(Paths.get(GRADLE_FILE));
            boolean inDependencies = false;

            List<String> newLines = new ArrayList<>();
            Set<String> existingPackages = new HashSet<>(); ///////////////////

            for (String line : lines) {
                for (String pkg : pkgs) {
                    if (line.contains(pkg)) {
                        existingPackages.add(pkg); ///////////////////
                    }
                }

                newLines.add(line);
                if (line.trim().equals("dependencies {")) {
                    for (int i = 0; i < pkgs.length; i++) {
                        if (!existingPackages.contains(pkgs[i])) {
                            newLines.add("    implementation '" + pkgs[i] + ":" + versions[i] + "'"); ///////////////////
                        }
                    }
                    inDependencies = true;
                }

                if (inDependencies && line.trim().equals("}")) {
                    inDependencies = false;
                }
            }

            Files.write(Paths.get(GRADLE_FILE), newLines); ///////////////////
            for (int i = 0; i < pkgs.length; i++) {
                if (existingPackages.contains(pkgs[i])) {
                    System.out.println("Install Fail: package already exists -> " + pkgs[i]);
                } else {
                    System.out.println("Install Success: " + pkgs[i] + ":" + versions[i]);
                }
            }

        } catch (IOException e) {
            System.out.println("build.gradle processing error: " + e.getMessage());
        }
    }

    public void updateDependency(String[] pkgs, String[] versions) { ///////////////////
        try {
            List<String> lines = Files.readAllLines(Paths.get(GRADLE_FILE));
            List<String> newLines = new ArrayList<>();
            Set<String> updatedPkgs = new HashSet<>(); ///////////////////
            Set<String> skippedPkgs = new HashSet<>(); ///////////////////

            for (String line : lines) {
                boolean matched = false;
                for (int i = 0; i < pkgs.length; i++) {
                    Pattern pattern = Pattern.compile("(['\"])(" + Pattern.quote(pkgs[i]) + ")(?::(.+?))?\\1");
                    Matcher matcher = pattern.matcher(line);
                    if (matcher.find()) {
                        matched = true;
                        String currentVersion = matcher.group(3);
                        if (currentVersion != null && currentVersion.equals(versions[i])) {
                            skippedPkgs.add(pkgs[i]); ///////////////////
                            newLines.add(line);
                        } else {
                            newLines.add(matcher.replaceAll("'" + pkgs[i] + ":" + versions[i] + "'")); ///////////////////
                            updatedPkgs.add(pkgs[i]); ///////////////////
                        }
                        break; // Stop checking other pkgs for this line
                    }
                }
                if (!matched) {
                    newLines.add(line);
                }
            }

            Files.write(Paths.get(GRADLE_FILE), newLines); ///////////////////
            for (int i = 0; i < pkgs.length; i++) {
                if (updatedPkgs.contains(pkgs[i])) {
                    System.out.println("Update Success: " + pkgs[i] + ":" + versions[i]);
                } else if (skippedPkgs.contains(pkgs[i])) {
                    System.out.println("Update Fail: already latest version -> " + pkgs[i]);
                } else {
                    System.out.println("Update Fail: package to update not found -> " + pkgs[i]);
                }
            }

        } catch (IOException e) {
            System.err.println("build.gradle processing error: " + e.getMessage());
        }
    }

    public void removeDependency(String[] pkgs) { ///////////////////
        try {
            List<String> lines = Files.readAllLines(Paths.get(GRADLE_FILE));
            List<String> newLines = new ArrayList<>();
            Set<String> removedPkgs = new HashSet<>(); ///////////////////

            for (String line : lines) {
                boolean matched = false;
                for (String pkg : pkgs) {
                    if (line.contains(pkg + ":")) { ///////////////////
                        removedPkgs.add(pkg); ///////////////////
                        matched = true;
                        break;
                    }
                }
                if (!matched) {
                    newLines.add(line);
                }
            }

            Files.write(Paths.get(GRADLE_FILE), newLines); ///////////////////
            for (String pkg : pkgs) {
                if (removedPkgs.contains(pkg)) {
                    System.out.println("Delete Success: " + pkg);
                } else {
                    System.out.println("Delete Fail: package to remove not found -> " + pkg);
                }
            }

        } catch (IOException e) {
            System.err.println("build.gradle processing error: " + e.getMessage());
        }
    }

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
            List<String> lines = Files.readAllLines(Paths.get(GRADLE_FILE));
//            Pattern pattern = Pattern.compile("(['\"])(" + Pattern.quote(pkg) + "):(.+?)\\1");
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
                Files.write(Paths.get(GRADLE_FILE), newLines);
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
            List<String> lines = Files.readAllLines(Paths.get(GRADLE_FILE));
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
                Files.write(Paths.get(GRADLE_FILE), newLines);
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
            List<String> lines = Files.readAllLines(Paths.get(GRADLE_FILE));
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

            ProcessBuilder builder = new ProcessBuilder(gradleCommand, "build", "--refresh-dependencies");

            // Show console output
            builder.inheritIO();

            Process process = builder.start();
            int exitCode = process.waitFor();

            if (exitCode == 0) {
                System.out.println("Dependencies refreshed successfully.");
            } else {
                System.err.println("Dependency refresh failed (code " + exitCode + ").");
            }
        } catch (Exception e) {
            System.err.println("Dependency refresh error: " + e.getMessage());
        }
    }
}
