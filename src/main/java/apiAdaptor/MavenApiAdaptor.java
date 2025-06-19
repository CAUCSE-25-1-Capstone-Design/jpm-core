package apiAdaptor;

import java.io.*;
import java.nio.file.*;
import java.util.List;
import java.util.Map;

/**
 * todo: ApiAdaptor 테스트 진행
 */
public class MavenApiAdaptor implements BuildApiAdaptor {

    public boolean build(Map<String, String> options) {
        try {
            String command = "mvn clean package";
            if (options != null && "true".equalsIgnoreCase(options.get("skipTests"))) {
                command += " -DskipTests";
            }
            if (options != null && "true".equalsIgnoreCase(options.get("verbose"))) {
                command += " -X";
            }

            ProcessBuilder builder = new ProcessBuilder(command.split(" "));
            builder.inheritIO();
            Process process = builder.start();
            int exitCode = process.waitFor();

            return exitCode == 0;
        } catch (Exception e) {
            System.err.println("Build Fail: " + e.getMessage());
            return false;
        }
    }

    public boolean test(Map<String, String> options) {
        try {
            String command = "mvn test";
            if (options != null && "true".equalsIgnoreCase(options.get("verbose"))) {
                command += " -X";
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

    public boolean run(String mainClass, List<String> args) {
        try {
            if (mainClass == null || mainClass.isEmpty() || mainClass.equals("Optional.empty")) {
                System.out.println("Run Fail: Please input 'jpm set --main=<package.Class>' for runnable project.");
                return false;
            }

            StringBuilder commandBuilder = new StringBuilder();
            commandBuilder.append("mvn exec:java -Dexec.mainClass=").append(mainClass);

            if (args != null && !args.isEmpty()) {
                StringBuilder argString = new StringBuilder();
                for (String arg : args) {
                    argString.append(arg).append(" ");
                }
                commandBuilder.append(" -Dexec.args=\"").append(argString.toString().trim()).append("\"");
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

    public boolean clean() {
        try {
            ProcessBuilder builder = new ProcessBuilder("mvn", "clean");
            builder.inheritIO();
            Process process = builder.start();
            int exitCode = process.waitFor();

            return exitCode == 0;
        } catch (Exception e) {
            System.err.println("Clean Fail: " + e.getMessage());
            return false;
        }
    }

    public String getToolVersion() {
        try {
            ProcessBuilder builder = new ProcessBuilder("mvn", "-v");
            Process process = builder.start();

            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("Apache Maven")) {
                    return line.trim();  // e.g., "Apache Maven 3.8.7"
                }
            }

            process.waitFor();
            return "Unknown";
        } catch (Exception e) {
            System.err.println("Version Detect Fail: " + e.getMessage());
            return null;
        }
    }

    public boolean setMainClass(String mainClass) {
        try {
            Path pomPath = Paths.get("pom.xml");
            if (!Files.exists(pomPath)) {
                System.err.println("pom.xml not found");
                return false;
            }

            List<String> lines = Files.readAllLines(pomPath);
            boolean pluginFound = false;
            boolean execPluginExists = false;

            String execPluginBlock = String.join("\n",
                    "            <plugin>",
                    "                <groupId>org.codehaus.mojo</groupId>",
                    "                <artifactId>exec-maven-plugin</artifactId>",
                    "                <version>3.1.0</version>",
                    "                <configuration>",
                    "                    <mainClass>" + mainClass + "</mainClass>",
                    "                </configuration>",
                    "            </plugin>");

            for (String line : lines) {
                if (line.contains("<exec-maven-plugin>") || line.contains("<mainClass>")) {
                    execPluginExists = true;
                    break;
                }
                if (line.contains("<plugins>")) {
                    pluginFound = true;
                }
            }

            if (!execPluginExists) {
                List<String> newLines = new java.util.ArrayList<>();
                boolean inserted = false;
                for (int i = 0; i < lines.size(); i++) {
                    String line = lines.get(i);
                    newLines.add(line);
                    if (!inserted && line.contains("<plugins>")) {
                        newLines.add(execPluginBlock);
                        inserted = true;
                    }
                }
                Files.write(pomPath, newLines);
                System.out.println("mainClass 설정이 pom.xml에 추가되었습니다.");
            } else {
                System.out.println("exec-maven-plugin이 이미 설정되어 있습니다.");
            }

            return true;

        } catch (IOException e) {
            System.err.println("pom.xml processing error: " + e.getMessage());
            return false;
        }
    }
}
