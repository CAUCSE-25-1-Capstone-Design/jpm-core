package service;

import dependencyManager.*;
import jpm.core.BuildApiAdaptor;
import jpm.core.GradleApiAdaptor;
import jpm.core.ProjectDetector;
import jpm.core.metadata.GradleMetadataExtractor;
import jpm.core.metadata.MavenMetadataExtractor;
import jpm.core.metadata.MetadataExtractor;
import jpm.entity.ProjectMetadata;
import jpm.enums.BuildToolType;
import jpm.util.DebugPrinter;
import repository.MavenCentralSearcher;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashMap;

import static java.lang.System.exit;

public class CommandHandler {
    private DependencyManagementApi dependencyManager;
    private BuildApiAdaptor buildApiAdaptor;
    private MetadataExtractor metadataExtractor;
    private MavenCentralSearcher mavenCentralSearcher = new MavenCentralSearcher();
    private MetadataService metadataService = MetadataService.getInstance();
    private boolean isInitiated = false;

    public CommandHandler() {
        try {
            // 메타데이타 로드: 없다면 init 필요
            metadataService.loadMetadata();
            isInitiated = true;
            ProjectMetadata metadata = metadataService.getMetadata();
            this.metadataExtractor = resolveMetadataExtractor(metadata);
            this.dependencyManager = resolveDependencyManager(metadata);
            this.buildApiAdaptor = resolveBuildApiAdaptor(metadata);
        } catch (IOException e) {
            // IOException 무시 (메타데이타 로드 실패 -> handleCommand()로 실행 흐름 넘김)
        } catch (Exception e) {
            DebugPrinter.print("Unexpected exception: " + e);
            DebugPrinter.debug(Arrays.toString(e.getStackTrace()));
        }
    }

    private MetadataExtractor resolveMetadataExtractor(ProjectMetadata metadata) {
        return resolveMetadataExtractor(metadata.getBuildToolType());
    }

    private MetadataExtractor resolveMetadataExtractor(BuildToolType buildToolType) {
        return switch (buildToolType) {
            case GRADLE -> new GradleMetadataExtractor();
            case MAVEN -> new MavenMetadataExtractor();
            // ANT, IDE_INTELLIJ, IDE_ECLIPSE, UNKNOWN -> not implemented yet
            default -> throw new IllegalArgumentException("Build tool " + buildToolType + " not implemented yet");
        };
    }

    private DependencyManagementApi resolveDependencyManager(ProjectMetadata projectMetadata) {
        BuildToolType buildToolType = projectMetadata.getBuildToolType();
        if (buildToolType == null) {
            throw new IllegalStateException("Cannot find build tool info from metadata.");
        }

        return switch (buildToolType) {
            case GRADLE -> new GradleDependencyManager();
            // case MAVEN -> new MavenDependencyManager();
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
        if(!command.equals("init")) validateInitiated();
        String packageName = commandLine.length > 1 ? commandLine[1] : null;

        String[] args = commandLine.length > 1 ? Arrays.copyOfRange(commandLine, 1, commandLine.length) : null;

        switch (command) {
            case "init" :
                init();
                break;
            case "install":
                if(args != null) {
                    install(args[0]);
                }
                else {
                    System.out.println("Please enter package name");
                }
                break;
            case "update":
                if(args != null) {
                    update(args[0]);
                }
                else {
                    System.out.println("Please enter package name");
                }
                break;
            case "list":
                list();
                break;
            case "delete":
                if(args != null) {
                    delete(args[0]);
                }
                else {
                    System.out.println("Please enter package name");
                }
                break;
            case "build":
                build();
                break;
            case "test":
                test();
                break;
            case "run":
                run(args);
                break;
            case "clean":
                clean();
                break;
            case "-version":
                getToolVersion();
                break;
            case "set":
                set(args);
                break;
            case "getMetadata":
                getMetadata();
                break;
            case "refresh":
                refreshDependencies();
                break;
            default:
                if(command.startsWith("\"")) {
                    // 자연어
                    // 구현 필요
                    // 세 번째 인자 packagename 바꿀 필요 있음
                }
                System.out.println("Unknown command: " + command);
        }
    }
    
    public void init() {
        validateNotInitiated();

        // 메타데이터 추출
        DebugPrinter.print("- extracting metadata...");
        BuildToolType buildToolType = new ProjectDetector().detectBuildTool();
        DebugPrinter.print("- build tool for current project: " + buildToolType.toString().toLowerCase());
        MetadataExtractor extractor = resolveMetadataExtractor(buildToolType);
        ProjectMetadata metadata = extractor.extract(Paths.get(""));

        // 메타데이터 저장
        DebugPrinter.print("- saving metadata...");
        try {
            metadataService.setMetadata(metadata);
            DebugPrinter.print("- saved metadata");
        } catch (IOException e) {
            DebugPrinter.print("- exception while saving metadata: " + e.getMessage());
            DebugPrinter.debug(Arrays.toString(e.getStackTrace()));
        }
    }

    public void install(String[] pkgs) {
        if (pkgs == null) {
            System.out.println("Please specify a package name.");
            return;
        }

        String[] latestVersions = mavenCentralSearcher.getLatestVersions(pkgs);
        for(int i = 0; i < latestVersions.length; i++) {
            if (latestVersions[i] != null) {
                break;
            }
            if(i == latestVersions.length-1) {
                System.out.println("Install Fail: package not found.");
                return;
            }
        }

        dependencyManager.addDependency(pkgs, latestVersions);
        dependencyManager.refreshDependencies();
    }

    public void install(String pkg) {
        if (pkg == null) {
            System.out.println("Please specify a package name.");
            return;
        }

        String latestVersion = mavenCentralSearcher.getLatestVersion(pkg);

        if (latestVersion == null) {
            System.out.println("Install Fail: package not found.");
            return;
        }

        dependencyManager.addDependency(pkg, latestVersion);
    }

    public void update(String[] pkgs) {
        if (pkgs == null) {
            System.out.println("Please specify a package name.");
            return;
        }

        String[] latestVersions = mavenCentralSearcher.getLatestVersions(pkgs);
        for(int i = 0; i < latestVersions.length; i++) {
            if (latestVersions[i] != null) {
                break;
            }
            if(i == latestVersions.length-1) {
                System.out.println("package not found.");
                return;
            }
        }

        dependencyManager.updateDependency(pkgs, latestVersions);
        dependencyManager.refreshDependencies();
    }

    public void update(String pkg) {
        if (pkg == null) {
            System.out.println("Please specify a package name.");
            return;
        }

        String latestVersion = mavenCentralSearcher.getLatestVersion(pkg);

        if (latestVersion == null) {
            System.out.println("Install Fail: package not found.");
            return;
        }

        dependencyManager.updateDependency(pkg, latestVersion);
    }

    public void list() {
        dependencyManager.listDependencies();
    }

    public void delete(String[] pkgs) {
        if (pkgs == null) {
            System.out.println("Please specify a package name.");
            return;
        }

        dependencyManager.removeDependency(pkgs);
        dependencyManager.refreshDependencies();
    }

    public void delete(String pkg) {
        if (pkg == null) {
            System.out.println("Please specify a package name.");
            return;
        }

        dependencyManager.removeDependency(pkg);
    }

    public void refreshDependencies() {
        dependencyManager.refreshDependencies();
    }

    public void build() {
        boolean buildSuccess = buildApiAdaptor.build(new HashMap<String, String>()); // option 일단 null
        if(buildSuccess) {
            System.out.println("Build Success");
        }
        else {
            System.out.println("Build Fail");
        }
    }

    public void test() {
        boolean testSuccess = buildApiAdaptor.test(new HashMap<String, String>()); // option 일단 null
        if(testSuccess) {
            System.out.println("Test Success");
        }
        else {
            System.out.println("Test Fail");
        }
    }

    public void run(String[] args) {
        boolean runSuccess;
        if(args != null) {
            runSuccess = buildApiAdaptor.run(metadataService.getMetadata().getMainClass(), Arrays.asList(args));
        }
        else {
            runSuccess = buildApiAdaptor.run(metadataService.getMetadata().getMainClass(), null);
        }
        if(runSuccess) {
            System.out.println("Run Success");
        }
        else {
            System.out.println("Run Fail");
        }
    }

    public void clean() {
        boolean cleanSuccess = buildApiAdaptor.clean(); // option 일단 null
        if(cleanSuccess) {
            System.out.println("Clean Success");
        }
        else {
            System.out.println("Clean Fail");
        }
    }

    public void getToolVersion() {
        String version = buildApiAdaptor.getToolVersion(); // option 일단 null
        if(version != null && !version.equals("UnKnown")) {
            System.out.println(version);
        }
        else {
            System.out.println("Get Version Fail");
        }
    }

    public void set(String[] args) {
        if(args == null) {
            System.out.println("You need additional keyword.\nex: jpm set --main=Main");
            return;
        }

        if(args[0].startsWith("--main")) {
            String mainClass = args[0].substring(7);
            if(buildApiAdaptor.setMainClass(mainClass)) {
                if(metadataService.updateMetadataFile("mainClass", mainClass)) {
                    try {
                        metadataService.loadMetadata();
                    }
                    catch(Exception e) {
                        System.out.println("Load Metadata Fail");
                        return;
                    }
                    System.out.println("Set MainClass '" + mainClass + "' Success");
                }
            }
            else {
                System.out.println("Set Fail");
            }
        }
    }

    /** jpm init 완료한 상태인지 확인 (= 현재 디렉토리에 jpm metadata 파일이 존재하는지 확인) */
    private void validateInitiated() {
        if(!isInitiated) {
            DebugPrinter.print("jpm is not initiated. try 'jpm init'.");
            exit(1);
        }
    }

    /** jpm init 하지 않은 상태인지 확인 (= 현재 디렉토리에 jpm metadata 파일이 존재하지 않는지 확인) */
    private void validateNotInitiated() {
        if(isInitiated) {
            DebugPrinter.print("jpm is already initiated.");
            exit(0);
        }
    }

    public void getMetadata() {
        System.out.println(metadataService.getMetadata().toString());
    }

}
