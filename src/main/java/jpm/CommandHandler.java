package jpm;

import buildManager.GradleManager;

public class CommandHandler {
    private final GradleManager gradleManager = new GradleManager();
    private final MavenResolver mavenResolver = new MavenResolver();

    public void install(String pkg) {
        if (pkg == null) {
            System.out.println("패키지명을 입력하세요.");
            return;
        }

        String latestVersion = mavenResolver.getLatestVersion(pkg);
        if (latestVersion == null) {
            System.out.println("패키지를 찾을 수 없습니다: " + pkg);
            return;
        }

        gradleManager.addDependency(pkg, latestVersion);
        gradleManager.refreshDependencies();
    }

    public void update(String pkg) {
        if (pkg == null) {
            System.out.println("패키지명을 입력하세요.");
            return;
        }

        String latestVersion = mavenResolver.getLatestVersion(pkg);
        if (latestVersion == null) {
            System.out.println("패키지를 찾을 수 없습니다: " + pkg);
            return;
        }

        gradleManager.updateDependency(pkg, latestVersion);
        gradleManager.refreshDependencies();
    }

    public void list() {
        gradleManager.listDependencies();
    }

    public void delete(String pkg) {
        if (pkg == null) {
            System.out.println("패키지명을 입력하세요.");
            return;
        }

        gradleManager.removeDependency(pkg);
        gradleManager.refreshDependencies();
    }
}
