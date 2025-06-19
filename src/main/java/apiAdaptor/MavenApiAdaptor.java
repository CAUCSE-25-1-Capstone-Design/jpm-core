package apiAdaptor;

import java.util.List;
import java.util.Map;

public class MavenApiAdaptor implements BuildApiAdaptor {

    public boolean build(Map<String, String> options) { return true; }

    public boolean test(Map<String, String> options) { return true; }

    public boolean run(String mainClass, List<String> args) { return true; }

    public boolean clean() { return true; }

    public String getToolVersion() { return ""; }

    public boolean setMainClass(String mainClass) { return true; }
}
