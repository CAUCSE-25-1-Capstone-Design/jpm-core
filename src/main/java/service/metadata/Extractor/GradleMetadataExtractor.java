package service.metadata.Extractor;

import entity.Dependency;
import entity.ProjectMetadata;
import enums.BuildToolType;
import dev.DebugPrinter;

import org.gradle.tooling.GradleConnector;
import org.gradle.tooling.ProjectConnection;
import org.gradle.tooling.model.GradleProject;
import org.gradle.tooling.model.build.BuildEnvironment;
import org.gradle.tooling.model.idea.*;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Gradle 프로젝트의 메타데이터를 추출하는 클래스
 * Gradle Tooling API를 사용하여 정보를 추출합니다.
 */
public class GradleMetadataExtractor implements MetadataExtractor {

    @Override
    public ProjectMetadata extract(Path projectRoot) {
        DebugPrinter.info("- extracting project metadata");
        File projectDir = projectRoot.toFile();
        GradleConnector connector = GradleConnector.newConnector()
                .forProjectDirectory(projectDir);

        String mainClass = String.valueOf(extractMainClass(projectDir));

        try (ProjectConnection connection = connector.connect()) {
            // 프로젝트 모델 / 빌드 환경 모델 / IDEA 프로젝트 모델 추출
            GradleProject gradleProject = connection.getModel(GradleProject.class);
            BuildEnvironment buildEnvironment = connection.getModel(BuildEnvironment.class); // todo 여기서 시간 오래 걸림
            IdeaProject ideaProject = connection.getModel(IdeaProject.class);

            // 프로젝트 이름, 그룹, 버전 정보 추출
            String projectName = gradleProject.getName();
            // Gradle API에서는 그룹과 버전을 직접 제공하지 않아 추론 필요
            String projectGroup = inferProjectGroup(gradleProject, projectRoot);
            String projectVersion = inferProjectVersion(gradleProject);
            DebugPrinter.info("- project info: %s:%s (ver=%s)", projectGroup, projectName, projectVersion);

            // Java 버전 추출
            String javaVersion = extractJavaVersion(buildEnvironment);
            DebugPrinter.info("- using JDK " + javaVersion);

            // 소스 디렉토리, 테스트 디렉토리, 출력 디렉토리 추출
            List<Path> sourceDirectories = extractSourceDirectories(projectRoot);
            List<Path> testDirectories = extractTestDirectories(projectRoot);
            Path outputDirectory = extractOutputDirectory(projectRoot);

            // 의존성 추출
            List<Dependency> dependencies = extractDependencies(ideaProject);
            String dependencyInfos = "- current dependencies: \n" +
                    dependencies.stream()
                    .map(d -> String.format("  - %s:%s:%s (scope=%s)", d.getGroupId(), d.getArtifactId(), d.getVersion(), d.getScope()))
                    .collect(Collectors.joining("\n"));
            DebugPrinter.info(dependencyInfos);

            // 커스텀 설정 추출
            Map<String, String> customSettings = extractCustomSettings(gradleProject, buildEnvironment);

            // 프로젝트 메타데이터 빌드
            ProjectMetadata metadata = ProjectMetadata.builder()
                    .buildToolType(BuildToolType.GRADLE)
                    .mainClass(mainClass)
                    .projectRootPath(projectRoot)
                    .buildFilePath(findBuildFilePath(projectRoot))
                    .sourceDirectories(sourceDirectories)
                    .testDirectories(testDirectories)
                    .outputDirectory(outputDirectory)
                    .projectName(projectName)
                    .projectGroup(projectGroup)
                    .projectVersion(projectVersion)
                    .javaVersion(javaVersion)
                    .dependencies(dependencies)
                    .customSettings(customSettings)
                    .build();

            DebugPrinter.debug(metadata.toString());
            return metadata;
        } catch (Exception e) {
            throw new RuntimeException("Gradle 프로젝트 메타데이터 추출 중 오류 발생", e);
        }
    }

//    public Optional<String> extractMainClass(File projectDir) {
//        File buildFile = new File(projectDir, "build.gradle");
//        if (!buildFile.exists()) buildFile = new File(projectDir, "build.gradle.kts");
//        if (!buildFile.exists()) return Optional.empty();
//
//        try {
//            List<String> lines = Files.readAllLines(buildFile.toPath());
//            for (String line : lines) {
//                if (line.contains("mainClassName") || line.contains("mainClass")) {
//                    Matcher m = Pattern.compile("mainClass(Name)?\\s*=\\s*[\"'](.+)[\"']").matcher(line);
//                    if (m.find()) return Optional.of(m.group(2));
//                }
//            }
//        } catch (IOException e) {
//            e.printStackTrace();
//        }
//        return Optional.empty();
//    }

    public Optional<String> extractMainClass(File projectDir) {
        File buildFile = new File(projectDir, "build.gradle");
        if (!buildFile.exists()) buildFile = new File(projectDir, "build.gradle.kts");

        if (buildFile.exists()) {
            try {
                List<String> lines = Files.readAllLines(buildFile.toPath());
                for (String line : lines) {
                    if (line.contains("mainClassName") || line.contains("mainClass")) {
                        Matcher m = Pattern.compile("mainClass(Name)?\\s*=\\s*[\"'](.+)[\"']").matcher(line);
                        if (m.find()) return Optional.of(m.group(2));
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        // build.gradle 파일이 없거나 mainClass 설정이 없을 경우 → 소스코드 탐색
        Path srcPath = projectDir.toPath().resolve("src/main/java");
        if (!Files.exists(srcPath)) return Optional.empty();

        try (Stream<Path> stream = Files.walk(srcPath)) {
            for (Path javaFile : (Iterable<Path>) stream.filter(p -> p.toString().endsWith(".java"))::iterator) {
                List<String> lines = Files.readAllLines(javaFile);
                for (String line : lines) {
                    if (line.contains("public static void main(String[] args)")) {
                        Path relative = srcPath.relativize(javaFile);
                        String className = relative.toString()
                                .replace(File.separatorChar, '.')
                                .replaceAll("\\.java$", "");
                        return Optional.of(className);
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        return Optional.empty();
    }

    @Override
    public boolean isApplicable(Path projectRoot) {
        // build.gradle 또는 build.gradle.kts 파일이 있는지 확인
        return Files.exists(projectRoot.resolve("build.gradle")) ||
                Files.exists(projectRoot.resolve("build.gradle.kts"));
    }

    private String inferProjectGroup(GradleProject gradleProject, Path projectRoot) {
        try {
            // 1. build.gradle 파일 파싱 시도
            String group = extractProjectGroupFromBuildGradle(projectRoot);
            if (group != null && !group.isEmpty()) {
                return group;
            }
            // 2. settings.gradle 파일 확인
            group = extractProjectGroupFromSettingsGradle(projectRoot);
            if (group != null && !group.isEmpty()) {
                return group;
            }
            // 3. 패키지 구조에서 추론
            group = inferProjectGroupFromPackageStructure(projectRoot);
            if (group != null && !group.isEmpty()) {
                return group;
            }
            // 4. 대체 방법: 프로젝트 이름에서 유추
            String projectName = gradleProject.getName();
            if (projectName.contains("-")) {
                // 예: "spring-boot" -> "org.springframework"
                return "org." + projectName.split("-")[0];
            }
        } catch (Exception e) {
            DebugPrinter.debug("그룹 추출 중 오류 발생: " + e.getMessage());
        }

        // 기본값 반환
        return "";
    }

    /**
     * build.gradle 파일에서 그룹 정보를 추출합니다.
     *
     * @param projectRoot 프로젝트 루트 디렉토리 경로
     * @return 추출된 그룹 ID 또는 null
     */
    private String extractProjectGroupFromBuildGradle(Path projectRoot) throws IOException {
        // 가능한 빌드 파일 경로 확인 (Groovy 또는 Kotlin DSL)
        Path buildGradlePath = projectRoot.resolve("build.gradle");
        Path buildGradleKtsPath = projectRoot.resolve("build.gradle.kts");
        
        String content;
        if(Files.exists(buildGradlePath)) content = Files.readString(buildGradlePath); // Groovy DSL 확인
        else if (Files.exists(buildGradleKtsPath)) content = Files.readString(buildGradleKtsPath); // Kotlin DSL 확인
        else return null; // 빌드 파일 없음

        // 패턴 1: group = 'com.example'
        Matcher matcher = Pattern.compile("group\\s*=\\s*['\"]([^'\"]+)['\"]").matcher(content);
        if (matcher.find()) {
            return matcher.group(1);
        }

        // 패턴 2: group 'com.example'
        matcher = Pattern.compile("group\\s+['\"]([^'\"]+)['\"]").matcher(content);
        if (matcher.find()) {
            return matcher.group(1);
        }

        return null;
    }

    /**
     * settings.gradle 파일에서 그룹 정보를 추출합니다.
     *
     * @param projectRoot 프로젝트 루트 디렉토리 경로
     * @return 추출된 그룹 ID 또는 null
     */
    private String extractProjectGroupFromSettingsGradle(Path projectRoot) throws IOException {
        // 가능한 설정 파일 경로 확인 (Groovy 또는 Kotlin DSL)
        Path settingsPath = projectRoot.resolve("settings.gradle");
        Path settingsKtsPath = projectRoot.resolve("settings.gradle.kts");

        String content;
        if(Files.exists(settingsPath)) content = Files.readString(settingsPath); // Groovy DSL 확인
        else if (Files.exists(settingsKtsPath)) content = Files.readString(settingsKtsPath); // Kotlin DSL 확인
        else return null; // 설정 파일 없음

        // 패턴: rootProject.group = 'com.example'
        Pattern pattern = Pattern.compile("rootProject\\.group\\s*=\\s*['\"]([^'\"]+)['\"]");
        Matcher matcher = pattern.matcher(content);
        if (matcher.find()) {
            return matcher.group(1);
        }

        return null;
    }

    /**
     * 프로젝트의 패키지 구조에서 그룹 ID를 추론합니다.
     *
     * @param projectRoot 프로젝트 루트 디렉토리 경로
     * @return 추론된 그룹 ID 또는 null
     */
    private String inferProjectGroupFromPackageStructure(Path projectRoot) throws IOException {
        // Java 소스에서 패키지 추출 시도
        String packageFromJava = extractPackageFromDirectory(
                projectRoot.resolve("src/main/java"),
                ".java",
                true);
        if (packageFromJava != null) {
            return packageFromJava;
        }

        // Kotlin 소스에서 패키지 추출 시도
        return extractPackageFromDirectory(
                projectRoot.resolve("src/main/kotlin"),
                ".kt",
                false);
    }

    /**
     * 소스 디렉토리에서 패키지명을 추출하는 헬퍼 메서드
     */
    private String extractPackageFromDirectory(Path directory, String fileExtension, boolean expectSemicolon) throws IOException {
        if (!Files.exists(directory) || !Files.isDirectory(directory)) {
            return null;
        }

        try (Stream<Path> files = Files.walk(directory)) {
            return files.filter(p -> p.toString().endsWith(fileExtension))
                    .findFirst()
                    .map(file -> {
                        try {
                            for (String line : Files.readAllLines(file)) {
                                line = line.trim();
                                if (line.startsWith("package ") && (!expectSemicolon || line.endsWith(";"))) {
                                    // 패키지 선언에서 패키지명 추출
                                    String pkg = expectSemicolon ?
                                            line.substring(8, line.length() - 1).trim() :
                                            line.substring(8).trim();

                                    // 마지막 부분 제거 (일반적으로 프로젝트/모듈 이름)
                                    int lastDot = pkg.lastIndexOf('.');
                                    return lastDot > 0 ? pkg.substring(0, lastDot) : pkg;
                                }
                            }
                            return null;
                        } catch (IOException e) {
                            return null;
                        }
                    })
                    .orElse(null);
        }
    }

    /**
     * 프로젝트 버전 정보를 추론합니다.
     * Gradle API에서는 버전 정보를 직접 제공하지 않으므로 추가 작업 필요
     */
    private String inferProjectVersion(GradleProject gradleProject) {
        // todo
        // 기본값 설정
        return "unspecified";  // Gradle의 기본 버전값
    }

    /**
     * Java 버전 정보를 추출합니다.
     * 경로에서 정규식을 사용하여 버전을 추출합니다.
     */
    private String extractJavaVersion(BuildEnvironment buildEnvironment) {
        // Java 홈 디렉토리 경로 가져오기
        String javaHome = buildEnvironment.getJava().getJavaHome().getPath();
        DebugPrinter.debug("Java Home: " + javaHome);

        try {
            // 정규식을 사용하여 JDK 배포판 이름과 버전 번호 추출
            Pattern versionPattern = Pattern.compile("(?:jdk|corretto|openjdk|java|adoptopenjdk|temurin|zulu|graalvm|liberica)(?:[\\-_])?(?:(1\\.[0-9]+|[0-9]+)(?:\\.[0-9]+)*)");
            Matcher matcher = versionPattern.matcher(javaHome);

            if (matcher.find()) {
                // 캡처된 전체 매치 출력 (디버깅용)
                String fullMatch = matcher.group(0);
                DebugPrinter.debug("Full regex match: " + fullMatch);

                // 버전 부분 추출 시도
                String version = null;
                if (matcher.groupCount() >= 1) {
                    version = matcher.group(1);  // 첫 번째 캡처 그룹 (버전)
                } else {
                    // 캡처 그룹이 없는 경우 전체 매치에서 숫자만 추출
                    Pattern numPattern = Pattern.compile("(1\\.[0-9]+|[0-9]+)(?:\\.[0-9]+)*");
                    Matcher numMatcher = numPattern.matcher(fullMatch);
                    if (numMatcher.find()) {
                        version = numMatcher.group(1);
                    }
                }

                if (version != null) {
                    DebugPrinter.debug("Extracted version: " + version);
                    return getMajorVersion(version);
                }
            }

            // 정규식으로 추출 실패한 경우, 단순 숫자 패턴 검색
            Pattern numPattern = Pattern.compile("(1\\.[0-9]+|[0-9]+)(?:\\.[0-9]+)*");
            Matcher numMatcher = numPattern.matcher(javaHome);
            if (numMatcher.find()) {
                String version = numMatcher.group(1);
                DebugPrinter.debug("Extracted version from numeric pattern: " + version);
                return getMajorVersion(version);
            }
        } catch (Exception e) {
            DebugPrinter.debug("Error extracting Java version: " + e.getMessage());
        }

        // 기본값 반환
        DebugPrinter.debug("Using default Java version: 1.8");
        return "1.8";
    }

    /**
     * 버전 문자열에서 메이저 버전을 추출합니다.
     * 예: "1.8.0_291" -> "8", "11.0.12" -> "11"
     */
    private String getMajorVersion(String version) {
        // 1.8 형식 처리
        if (version.startsWith("1.")) {
            // 1.8.x_xxx에서 8 추출
            return version.substring(2, 3);
        }

        // 11.0.x, 17.0.x 형식 처리
        int dotIndex = version.indexOf('.');
        if (dotIndex > 0) {
            // 11.0.x에서 11 추출
            return version.substring(0, dotIndex);
        }

        // 이미 메이저 버전만 있는 경우
        return version;
    }

    /**
     * 소스 디렉토리 목록을 추출합니다.
     * Gradle 표준 디렉토리 구조 기반
     */
    private List<Path> extractSourceDirectories(Path projectRoot) {
        List<Path> sourceDirectories = new ArrayList<>();

        // Gradle 표준 소스 디렉토리 추가
        Path mainJava = projectRoot.resolve("src/main/java");
        Path mainResources = projectRoot.resolve("src/main/resources");

        if (Files.exists(mainJava)) {
            sourceDirectories.add(mainJava);
        }

        if (Files.exists(mainResources)) {
            sourceDirectories.add(mainResources);
        }

        return sourceDirectories;
    }

    /**
     * 테스트 디렉토리 목록을 추출합니다.
     * Gradle 표준 디렉토리 구조 기반
     */
    private List<Path> extractTestDirectories(Path projectRoot) {
        List<Path> testDirectories = new ArrayList<>();

        // Gradle 표준 테스트 디렉토리 추가
        Path testJava = projectRoot.resolve("src/test/java");
        Path testResources = projectRoot.resolve("src/test/resources");

        if (Files.exists(testJava)) {
            testDirectories.add(testJava);
        }

        if (Files.exists(testResources)) {
            testDirectories.add(testResources);
        }

        return testDirectories;
    }

    /**
     * 출력 디렉토리를 추출합니다.
     * Gradle 표준 출력 디렉토리 기반
     */
    private Path extractOutputDirectory(Path projectRoot) {
        // Gradle 표준 출력 디렉토리
        return projectRoot.resolve("build/classes/java/main");
    }

    /**
     * 빌드 파일 경로를 찾습니다.
     */
    private Path findBuildFilePath(Path projectRoot) {
        Path gradleBuild = projectRoot.resolve("build.gradle");
        Path kotlinBuild = projectRoot.resolve("build.gradle.kts");

        if (Files.exists(gradleBuild)) {
            return gradleBuild;
        } else if (Files.exists(kotlinBuild)) {
            return kotlinBuild;
        }

        return null;
    }

    /**
     * 의존성 정보를 추출합니다.
     * 먼저 커스텀 Gradle 태스크를 통해 정확한 의존성 정보를 가져오려 시도하고,
     * 실패할 경우 IDEA 모델을 사용한 대체 방법을 사용합니다.
     */
    private List<Dependency> extractDependencies(IdeaProject ideaProject) {
        // 커스텀 Gradle 태스크로 의존성 추출 시 의존성의 GroupId 등을 더 확실히 추출할 수 있음
        // - 그러나 Gradle 태스크 실행을 위해 Gradle Daemon을 새로 시작해야하므로 시간이 오래 걸림
        // - 그러므로 IDEA 모델을 사용한 대체 방법 사용
        return extractDependenciesUsingIdeaModel(ideaProject);
    }

    /**
     * 리소스에서 문자열로 파일을 로드합니다.
     */
    private String loadResourceAsString(String resourcePath) throws IOException {
        try (InputStream is = getClass().getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new IOException("리소스를 찾을 수 없습니다: " + resourcePath);
            }
            java.util.Scanner scanner = new java.util.Scanner(is, "UTF-8").useDelimiter("\\A");
            return scanner.hasNext() ? scanner.next() : "";
        }
    }

    /**
     * IDEA 모델을 통해 의존성 정보를 추출합니다.
     * 이 방법은 커스텀 태스크를 통한 추출이 불가능할 때 대체 방법으로 사용됩니다.
     */
    private List<Dependency> extractDependenciesUsingIdeaModel(IdeaProject ideaProject) {
        List<Dependency> dependencies = new ArrayList<>();


        // 모든 모듈에 대해 반복
        for (IdeaModule module : ideaProject.getModules()) {
            // 모듈의 의존성 추출
            for (IdeaDependency ideaDependency : module.getDependencies()) {
                // 단일 라이브러리 의존성인 경우 처리
                if (ideaDependency instanceof IdeaSingleEntryLibraryDependency) {
                    IdeaSingleEntryLibraryDependency libDep = (IdeaSingleEntryLibraryDependency) ideaDependency;

                    // 파일 경로에서 의존성 정보 추출
                    File file = libDep.getFile();
                    String fileName = file.getName();

                    // 파일 이름에서 groupId, artifactId, version 추출 시도
                    // 예: commons-lang3-3.9.jar -> groupId: org.apache.commons, artifactId: commons-lang3, version: 3.9
                    DependencyInfo depInfo = parseDependencyFileName(fileName);

                    // 스코프 결정
                    String scope = determineScope(libDep.getScope());

                    Dependency dependency = Dependency.builder()
                            .groupId(depInfo.groupId)
                            .artifactId(depInfo.artifactId)
                            .version(depInfo.version)
                            .scope(scope)
                            .optional(false)  // IDEA 모델에서는 optional 정보를 직접 제공하지 않음
                            .build();

                    dependencies.add(dependency);
                }
            }
        }

        return dependencies;
    }

    /**
     * 의존성 파일 이름에서 groupId, artifactId, version 정보를 추출합니다.
     * 파일 이름 파싱은 완벽하지 않으므로 실제 구현에서는 더 정교한 방법 필요
     */
    private DependencyInfo parseDependencyFileName(String fileName) {
        // 확장자 제거
        String nameWithoutExt = fileName;
        if (fileName.endsWith(".jar")) {
            nameWithoutExt = fileName.substring(0, fileName.length() - 4);
        }

        // 버전 정보 추출 시도 (숫자-숫자 패턴)
        int lastDashIndex = nameWithoutExt.lastIndexOf('-');

        String artifactId = nameWithoutExt;
        String version = "unknown";
        String groupId = "unknown";

        if (lastDashIndex > 0) {
            String potentialVersion = nameWithoutExt.substring(lastDashIndex + 1);
            if (potentialVersion.matches("^[0-9].*")) {
                version = potentialVersion;
                artifactId = nameWithoutExt.substring(0, lastDashIndex);

                // groupId 추론 (일반적으로 artifactId와 관련)
                groupId = inferGroupId(artifactId);
            }
        }

        return new DependencyInfo(groupId, artifactId, version);
    }

    /**
     * artifactId를 기반으로 groupId를 추론합니다.
     * 완벽한 추론은 불가능하므로 실제 구현에서는 더 정교한 방법 필요
     */
    private String inferGroupId(String artifactId) {
        // 일반적인 패턴에 기반한 groupId 추론
        // 예: commons-lang3 -> org.apache.commons
        if (artifactId.startsWith("commons-")) {
            return "org.apache.commons";
        } else if (artifactId.startsWith("junit")) {
            return "junit";
        } else if (artifactId.startsWith("log4j")) {
            return "org.apache.logging.log4j";
        } else if (artifactId.startsWith("slf4j")) {
            return "org.slf4j";
        }

        // 기본값
        return artifactId;
    }

    /**
     * IDEA 스코프를 Maven/Gradle 스코프로 변환합니다.
     */
    private String determineScope(IdeaDependencyScope scope) {
        String scopeName = scope.getScope();

        switch (scopeName) {
            case "COMPILE":
                return "compile";
            case "TEST":
                return "test";
            case "RUNTIME":
                return "runtime";
            case "PROVIDED":
                return "provided";
            default:
                return "compile";  // 기본값
        }
    }

    /**
     * 커스텀 설정을 추출합니다.
     * BuildEnvironment에서 Gradle 버전 정보를 가져옵니다.
     */
    private Map<String, String> extractCustomSettings(GradleProject gradleProject, BuildEnvironment buildEnvironment) {
        Map<String, String> customSettings = new HashMap<>();

        // Gradle 프로젝트 속성 추출
        customSettings.put("gradle.version", buildEnvironment.getGradle().getGradleVersion());
        customSettings.put("gradle.projectPath", gradleProject.getPath());

        return customSettings;
    }

    /**
     * 의존성 정보를 담는 내부 클래스
     */
    private static class DependencyInfo {
        private final String groupId;
        private final String artifactId;
        private final String version;

        public DependencyInfo(String groupId, String artifactId, String version) {
            this.groupId = groupId;
            this.artifactId = artifactId;
            this.version = version;
        }
    }



    /** Gradle 프로젝트 잘 뽑는지 확인 */
    public static void main(String[] args) {
        try {
            // 프로젝트 경로 결정 (인자로 받거나 현재 디렉토리 사용)
            Path projectPath;
            if (args.length > 0) {
                projectPath = Paths.get(args[0]);
                System.out.println("지정된 프로젝트 경로를 사용합니다: " + projectPath.toAbsolutePath());
            } else {
                projectPath = Paths.get("").toAbsolutePath();
                System.out.println("현재 디렉토리를 프로젝트 경로로 사용합니다: " + projectPath);
            }

            // Gradle 메타데이터 추출 테스트 실행
            testGradleMetadataExtractor(projectPath);

        } catch (Exception e) {
            System.err.println("테스트 실행 중 오류 발생:");
            e.printStackTrace();
        }
    }

    private static void testGradleMetadataExtractor(Path projectPath) {
        System.out.println("===== GradleMetadataExtractor 테스트 시작 =====");

        // GradleMetadataExtractor 인스턴스 생성
        GradleMetadataExtractor extractor = new GradleMetadataExtractor();

        // 주어진 경로에 적용 가능한지 확인
        boolean isApplicable = extractor.isApplicable(projectPath);
        System.out.println("이 경로에 GradleMetadataExtractor 적용 가능 여부: " + isApplicable);

        if (!isApplicable) {
            System.out.println("이 경로에는 Gradle 프로젝트가 없습니다.");
            System.out.println("build.gradle 또는 build.gradle.kts 파일이 필요합니다.");
            return;
        }

        // 메타데이터 추출
        System.out.println("\nGradle 프로젝트 메타데이터 추출 중...");
        ProjectMetadata metadata = extractor.extract(projectPath);

        // 추출된 메타데이터 출력
        printMetadata(metadata);

        System.out.println("\n===== GradleMetadataExtractor 테스트 완료 =====");
    }


    private static void printMetadata(ProjectMetadata metadata) {
        System.out.println("\n===== 추출된 Gradle 프로젝트 메타데이터 =====");
        System.out.println("프로젝트 이름: " + metadata.getProjectName());

        System.out.println("프로젝트 그룹: " + metadata.getProjectGroup());
        System.out.println("프로젝트 버전: " + metadata.getProjectVersion());
        System.out.println("Java 버전: " + metadata.getJavaVersion());
        System.out.println("빌드 도구: " + metadata.getBuildToolType());
        System.out.println("프로젝트 루트 경로: " + metadata.getProjectRootPath());
        System.out.println("빌드 파일 경로: " + metadata.getBuildFilePath());

        System.out.println("\n----- 소스 디렉토리 -----");
        metadata.getSourceDirectories().forEach(dir -> System.out.println("- " + dir));

        System.out.println("\n----- 테스트 디렉토리 -----");
        metadata.getTestDirectories().forEach(dir -> System.out.println("- " + dir));

        System.out.println("\n----- 출력 디렉토리 -----");
        System.out.println(metadata.getOutputDirectory());

        System.out.println("\n----- 의존성 (" + metadata.getDependencies().size() + "개) -----");
        for (Dependency dep : metadata.getDependencies()) {
            System.out.println(String.format("- %s:%s:%s (%s, optional=%b)",
                    dep.getGroupId(), dep.getArtifactId(), dep.getVersion(),
                    dep.getScope(), dep.isOptional()));
        }

        System.out.println("\n----- 커스텀 설정 -----");
        metadata.getCustomSettings().forEach((key, value) ->
                System.out.println("- " + key + " = " + value));
    }
}

