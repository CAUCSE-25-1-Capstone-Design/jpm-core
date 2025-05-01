package service;

import dependencyManager.*;
import repository.MavenCentralSearcher;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;

public class CommandHandler {
    private final DependencyManagementAPI dependencyManager;
    private final MavenCentralSearcher mavenCentralSearcher = new MavenCentralSearcher();

    public CommandHandler() {
        this.dependencyManager = resolveDependencyManager();
    }

    private DependencyManagementAPI resolveDependencyManager() {
        String buildTool = readBuildToolFromMeta();
        if (buildTool == null) {
            throw new IllegalStateException("Cannot find build tool info from metadata file (.jpm-meta).");
        }

        return switch (buildTool.toLowerCase()) {
            case "gradle" -> new GradleDependencyManager();
            case "maven" -> new MavenDependencyManager();
            // case "none" -> new NoBuildToolDependencyManager(); needs implementation
            default -> throw new IllegalArgumentException("Unsupported build tool: " + buildTool);
        };
    }

    private String readBuildToolFromMeta() {
        try (BufferedReader reader = new BufferedReader(new FileReader(".jpm-meta"))) { // temporary metadata file name
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("buildTool=")) { // temporary metadata file structure
                    return line.split("=", 2)[1].trim();
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Error reading metadata file: " + e.getMessage());
        }
        return null;
    }

    public void executeCommand(String[] commandLine) {
        String command = commandLine[0];
        String packageName = commandLine.length > 1 ? commandLine[1] : null;

        switch (command) {
            case "install":
                install(packageName);
                break;
            case "update":
                update(packageName);
                break;
            case "list":
                list();
                break;
            case "delete":
                delete(packageName);
                break;
            default:
                System.out.println("Unknown command: " + command);
        }
    }

    public void install(String pkg) {
        if (pkg == null) {
            System.out.println("Please specify a package name.");
            return;
        }

        String latestVersion = mavenCentralSearcher.getLatestVersion(pkg);
        if (latestVersion == null) {
            System.out.println("Package not found: " + pkg);
            return;
        }

        dependencyManager.addDependency(pkg, latestVersion);
        dependencyManager.refreshDependencies();
    }

    public void update(String pkg) {
        if (pkg == null) {
            System.out.println("Please specify a package name.");
            return;
        }

        String latestVersion = mavenCentralSearcher.getLatestVersion(pkg);
        if (latestVersion == null) {
            System.out.println("Package not found: " + pkg);
            return;
        }

        dependencyManager.updateDependency(pkg, latestVersion);
        dependencyManager.refreshDependencies();
    }

    public void list() {
        dependencyManager.listDependencies();
    }

    public void delete(String pkg) {
        if (pkg == null) {
            System.out.println("Please specify a package name.");
            return;
        }

        dependencyManager.removeDependency(pkg);
        dependencyManager.refreshDependencies();
    }
}
