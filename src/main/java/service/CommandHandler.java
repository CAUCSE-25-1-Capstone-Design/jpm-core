package service;

import dependencyManager.*;
import jpm.core.BuildApiAdaptor;
import jpm.core.GradleApiAdaptor;
import jpm.entity.ProjectMetadata;
import jpm.enums.BuildToolType;
import repository.MavenCentralSearcher;

import java.nio.file.Paths;
import java.util.HashMap;

import static java.lang.System.exit;

public class CommandHandler {
    private final DependencyManagementApi dependencyManager;
    private final BuildApiAdaptor buildApiAdaptor;
    private final MavenCentralSearcher mavenCentralSearcher = new MavenCentralSearcher();

    public CommandHandler() {
        ProjectMetadata projectMetadata = getMetadata();

        this.dependencyManager = resolveDependencyManager(projectMetadata);
        this.buildApiAdaptor = resolveBuildApiAdaptor(projectMetadata);
    }

    private ProjectMetadata getMetadata() {
        MetadataService metadataService = MetadataService.getInstance();

        try {
            metadataService.loadMetadata(Paths.get("").toAbsolutePath());
        }
        catch(Exception e) {
            System.out.println("Metadata file load fail: " + e.getMessage());
            exit(1);
        }

        return metadataService.getMetadata();
    }

    private DependencyManagementApi resolveDependencyManager(ProjectMetadata projectMetadata) {
        BuildToolType buildToolType = projectMetadata.getBuildToolType();
        if (buildToolType == null) {
            throw new IllegalStateException("Cannot find build tool info from metadata.");
        }

        return switch (buildToolType) {
            case GRADLE -> new GradleDependencyManager();
            case MAVEN -> new MavenDependencyManager();
            // case NONE -> new NoBuildToolDependencyManager(); needs implementation
            default -> throw new IllegalArgumentException("Unsupported build tool: " + buildToolType);
        };
    }

    private BuildApiAdaptor resolveBuildApiAdaptor(ProjectMetadata projectMetadata) {
        BuildToolType buildToolType = projectMetadata.getBuildToolType();
        if (buildToolType == null) {
            throw new IllegalStateException("Cannot find build tool info from metadata.");
        }

        return switch (buildToolType) {
            case GRADLE -> new GradleApiAdaptor();
            // case MAVEN -> new MavenApiAdaptor(); needs implementation
            // case NONE -> new NoBuildApiAdaptor(); needs implementation
            default -> throw new IllegalArgumentException("Unsupported build tool: " + buildToolType);
        };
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
            case "build":
                build();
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

    public void build() {
        boolean buildSuccess = buildApiAdaptor.build(new HashMap<String, String>()); // option 일단 null
        if(buildSuccess) {
            System.out.println("Build success.");
        }
        else {
            System.out.println("Build fail.");
        }
    }
}
