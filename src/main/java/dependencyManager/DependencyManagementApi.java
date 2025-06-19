package dependencyManager;

/**
 * 25-06-19 코드 정리 완료
 */

public interface DependencyManagementApi {
    void addDependency(String pkg, String version);
    void updateDependency(String pkg, String version);
    void removeDependency(String pkg);
    void listDependencies();
    void refreshDependencies();
}
