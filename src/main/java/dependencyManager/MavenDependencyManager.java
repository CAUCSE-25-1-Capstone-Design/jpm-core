package dependencyManager;

import java.nio.file.Path;
import java.nio.file.Paths;

public class MavenDependencyManager implements DependencyManagementApi {
    private static final String MAVEN_FILE = "pom.xml";
    private static final Path MAVEN_PATH = Paths.get(MAVEN_FILE);

    public void addDependency(String pkg, String version) {}
    public void updateDependency(String pkg, String version) {}
    public void removeDependency(String pkg) {}
    public void listDependencies() {}
    public void refreshDependencies() {}

}
