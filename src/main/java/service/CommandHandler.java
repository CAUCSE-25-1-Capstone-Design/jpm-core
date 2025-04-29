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
            throw new IllegalStateException("메타데이터 파일(.jpm-meta)에서 빌드 툴 정보를 찾을 수 없습니다.");
        }

        return switch (buildTool.toLowerCase()) {
            case "gradle" -> new GradleDependencyManager();
            case "maven" -> new MavenDependencyManager();
            // case "none" -> new NoBuildToolDependencyManager(); 구현 필요
            default -> throw new IllegalArgumentException("지원하지 않는 빌드 툴입니다: " + buildTool);
        };
    }

    private String readBuildToolFromMeta() {
        try (BufferedReader reader = new BufferedReader(new FileReader(".jpm-meta"))) { // 임시 메타데이터 파일 이름
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("buildTool=")) { // 임시 메타데이터 파일 구조
                    return line.split("=", 2)[1].trim();
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("메타파일 읽기 오류: " + e.getMessage());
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
                System.out.println("알 수 없는 명령어: " + command);
        }
    }

    public void install(String pkg) {
        if (pkg == null) {
            System.out.println("패키지명을 입력하세요.");
            return;
        }

        String latestVersion = mavenCentralSearcher.getLatestVersion(pkg);
        if (latestVersion == null) {
            System.out.println("패키지를 찾을 수 없습니다: " + pkg);
            return;
        }

        dependencyManager.addDependency(pkg, latestVersion);
        dependencyManager.refreshDependencies();
    }

    public void update(String pkg) {
        if (pkg == null) {
            System.out.println("패키지명을 입력하세요.");
            return;
        }

        String latestVersion = mavenCentralSearcher.getLatestVersion(pkg);
        if (latestVersion == null) {
            System.out.println("패키지를 찾을 수 없습니다: " + pkg);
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
            System.out.println("패키지명을 입력하세요.");
            return;
        }

        dependencyManager.removeDependency(pkg);
        dependencyManager.refreshDependencies();
    }
}
