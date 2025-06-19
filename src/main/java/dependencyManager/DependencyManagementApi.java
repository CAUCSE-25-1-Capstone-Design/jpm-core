package dependencyManager;

public interface DependencyManagementApi {
    void addDependency(String pkg, String version);
    void updateDependency(String pkg, String version);
    void removeDependency(String pkg);
    void listDependencies();
    void refreshDependencies();
}
