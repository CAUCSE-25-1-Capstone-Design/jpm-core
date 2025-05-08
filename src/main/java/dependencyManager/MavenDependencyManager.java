//package dependencyManager;
//
//import java.io.*;
//import java.nio.file.*;
//import java.util.*;
//import java.util.regex.*;
//
//public class MavenDependencyManager implements DependencyManagementApi {
//    private static final String MAVEN_FILE = "pom.xml";
//
//    @Override
//    public String addDependency(String pkg, String version) {
//        try {
//            List<String> lines = Files.readAllLines(Paths.get(MAVEN_FILE));
//            boolean alreadyExists = false;
//
//            List<String> newLines = new ArrayList<>();
//            for (String line : lines) {
//                if (line.contains(pkg)) {
//                    alreadyExists = true;
//                    break;
//                }
//
//                newLines.add(line);
//                if (line.trim().equals("<dependencies>")) {
//                    newLines.add("    <dependency>");
//                    newLines.add("        <groupId>" + pkg.split(":")[0] + "</groupId>");
//                    newLines.add("        <artifactId>" + pkg.split(":")[1] + "</artifactId>");
//                    newLines.add("        <version>" + version + "</version>");
//                    newLines.add("    </dependency>");
//                }
//            }
//
//            if (!alreadyExists) {
//                Files.write(Paths.get(MAVEN_FILE), newLines);
//                System.out.println("Package has been added: " + pkg + ":" + version);
//            } else {
//                System.out.println("The package already exists.");
//            }
//
//        } catch (IOException e) {
//            System.err.println("Error processing pom.xml: " + e.getMessage());
//        }
//    }
//
//    @Override
//    public String updateDependency(String pkg, String version) {
//        try {
//            List<String> lines = Files.readAllLines(Paths.get(MAVEN_FILE));
//            Pattern pattern = Pattern.compile("<dependency>.*?<groupId>" + Pattern.quote(pkg.split(":")[0]) + "</groupId>.*?<artifactId>" + Pattern.quote(pkg.split(":")[1]) + "</artifactId>.*?</dependency>", Pattern.DOTALL);
//
//            List<String> newLines = new ArrayList<>();
//            boolean found = false;
//
//            for (String line : lines) {
//                Matcher matcher = pattern.matcher(line);
//                if (matcher.find()) {
//                    String newLine = line.replaceAll("(<version>).*?(</version>)", "$1" + version + "$2");
//                    newLines.add(newLine);
//                    found = true;
//                } else {
//                    newLines.add(line);
//                }
//            }
//
//            if (found) {
//                Files.write(Paths.get(MAVEN_FILE), newLines);
//                System.out.println("Package has been updated: " + pkg + ":" + version);
//            } else {
//                System.out.println("Could not find the package to update.");
//            }
//
//        } catch (IOException e) {
//            System.err.println("Error processing pom.xml: " + e.getMessage());
//        }
//    }
//
//    @Override
//    public String removeDependency(String pkg) {
//        try {
//            List<String> lines = Files.readAllLines(Paths.get(MAVEN_FILE));
//            Pattern pattern = Pattern.compile("<dependency>.*?<groupId>" + Pattern.quote(pkg.split(":")[0]) + "</groupId>.*?<artifactId>" + Pattern.quote(pkg.split(":")[1]) + "</artifactId>.*?</dependency>", Pattern.DOTALL);
//
//            List<String> newLines = new ArrayList<>();
//            boolean removed = false;
//
//            for (String line : lines) {
//                if (pattern.matcher(line).find()) {
//                    removed = true;
//                } else {
//                    newLines.add(line);
//                }
//            }
//
//            if (removed) {
//                Files.write(Paths.get(MAVEN_FILE), newLines);
//                System.out.println("Package has been removed: " + pkg);
//            } else {
//                System.out.println("Could not find the package to remove.");
//            }
//
//        } catch (IOException e) {
//            System.err.println("Error processing pom.xml: " + e.getMessage());
//        }
//    }
//
//    @Override
//    public String listDependencies() {
//        try {
//            List<String> lines = Files.readAllLines(Paths.get(MAVEN_FILE));
//            System.out.println("=== Current package list ===");
//            for (String line : lines) {
//                if (line.trim().startsWith("<dependency>")) {
//                    String groupId = "";
//                    String artifactId = "";
//                    String version = "";
//                    while (!(line = lines.iterator().next()).trim().equals("</dependency>")) {
//                        if (line.trim().startsWith("<groupId>")) {
//                            groupId = line.trim().replace("<groupId>", "").replace("</groupId>", "");
//                        }
//                        if (line.trim().startsWith("<artifactId>")) {
//                            artifactId = line.trim().replace("<artifactId>", "").replace("</artifactId>", "");
//                        }
//                        if (line.trim().startsWith("<version>")) {
//                            version = line.trim().replace("<version>", "").replace("</version>", "");
//                        }
//                    }
//                    System.out.println(" - " + groupId + ":" + artifactId + ":" + version);
//                }
//            }
//        } catch (IOException e) {
//            System.err.println("Error reading pom.xml: " + e.getMessage());
//        }
//    }
//
//    @Override
//    public String refreshDependencies() {
//        try {
//            String os = System.getProperty("os.name").toLowerCase();
//            boolean isWindows = os.contains("win");
//
//            String mavenCommand = isWindows ? "mvn.cmd" : "mvn";
//            File mavenFile = new File(mavenCommand);
//
//            if (!mavenFile.exists()) {
//                System.out.println("Maven wrapper file not found, using system Maven instead.");
//                mavenCommand = "mvn";
//            }
//
//            ProcessBuilder builder = new ProcessBuilder(mavenCommand, "clean", "install");
//
//            // To view console output, use inheritIO
//            builder.inheritIO(); // Set to view output for debugging
//
//            Process process = builder.start();
//            int exitCode = process.waitFor();
//
//            if (exitCode == 0) {
//                System.out.println("Dependencies loaded successfully");
//            } else {
//                System.err.println("Failed to load dependencies (Exit code " + exitCode + ")");
//            }
//        } catch (Exception e) {
//            System.err.println("Error executing dependency load: " + e.getMessage());
//        }
//    }
//}
