package dependencyManager;

import dev.DebugPrinter;
import entity.Dependency;
import entity.ProjectMetadata;
import service.metadata.MetadataService;
import service.packageCrawling.MavenCentralSearcher;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Stack;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MavenDependencyManager implements DependencyManagementApi {
    private static final String MAVEN_FILE = "pom.xml";
    private static final Path MAVEN_PATH = Paths.get(MAVEN_FILE);
    private static final String BACKUP_SUFFIX = ".jpm-backup";

    private final MavenCentralSearcher searcher = new MavenCentralSearcher();
    private final MetadataService metadataService = MetadataService.getInstance();

    /**
     * 의존성 추가
     * @param pkg 패키지 좌표 (groupId:artifactId)
     * @param version 버전 (null이면 최신 버전 자동 검색)
     */
    @Override
    public void addDependency(String pkg, String version) {
        try {
            // 버전이 지정되지 않았으면 최신 버전 검색
            if (version == null) {
                version = searcher.getLatestVersion(pkg);
                if (version == null) {
                    System.out.println("Install Fail: package not found.");
                    return;
                }
            }

            // pom.xml 백업 생성
            createBackup();

            // pom.xml 읽기
            String pomContent = Files.readString(MAVEN_PATH);

            // 프로젝트 레벨 dependencies 블록 찾기
            DependenciesBlock block = findProjectDependenciesBlock(pomContent);
            if (block == null) {
                System.out.println("Install Fail: <dependencies> block not found in pom.xml");
                return;
            }

            // 중복 체크
            if (isDependencyExists(block.content, pkg)) {
                System.out.println("Install Fail: package already exist.");
                return;
            }

            // 새 dependency XML 생성
            String newDependency = generateDependencyXml(pkg, version, block.indentation);

            // dependencies 블록 업데이트
            String newBlockContent = block.content + newDependency;
            String newPomContent = pomContent.substring(0, block.contentStart) +
                    newBlockContent +
                    pomContent.substring(block.contentEnd);

            // 파일 저장
            Files.writeString(MAVEN_PATH, newPomContent);

            // Maven 검증 및 의존성 다운로드
            System.out.println("Install Success: " + pkg + ":" + version);
            updateMetadataAfterAdd(pkg, version);
//            if (validateAndResolve()) {
//                System.out.println("Install Success: " + pkg + ":" + version);
//
//                // 메타데이터 업데이트
//                updateMetadataAfterAdd(pkg, version);
//
//                deleteBackup();
//            } else {
//                restoreFromBackup();
//                System.out.println("Install Fail: Maven validation failed");
//            }

        } catch (Exception e) {
            restoreFromBackup();
            DebugPrinter.print("pom.xml processing error: " + e.getMessage());
            System.exit(1);
        }
    }

    /**
     * 의존성 업데이트
     */
    @Override
    public void updateDependency(String pkg, String version) {
        try {
            // 최신 버전 검색
            if (version == null) {
                version = searcher.getLatestVersion(pkg);
                if (version == null) {
                    System.out.println("Update Fail: package not found.");
                    return;
                }
            }

            createBackup();
            String pomContent = Files.readString(MAVEN_PATH);

            DependenciesBlock block = findProjectDependenciesBlock(pomContent);
            if (block == null) {
                System.out.println("Update Fail: <dependencies> block not found");
                return;
            }

            // 기존 의존성 찾기 및 업데이트
            String[] parts = pkg.split(":");
            if (parts.length != 2) {
                System.out.println("Update Fail: invalid package format. Use groupId:artifactId");
                return;
            }

            String groupId = parts[0];
            String artifactId = parts[1];

            // 기존 dependency 패턴 찾기
            Pattern dependencyPattern = Pattern.compile(
                    "(<dependency>\\s*\\n\\s*<groupId>" + Pattern.quote(groupId) + "</groupId>\\s*\\n\\s*" +
                            "<artifactId>" + Pattern.quote(artifactId) + "</artifactId>\\s*\\n\\s*" +
                            "<version>)[^<]+(</version>\\s*\\n\\s*</dependency>)",
                    Pattern.DOTALL
            );

            Matcher matcher = dependencyPattern.matcher(block.content);
            if (!matcher.find()) {
                System.out.println("Update Fail: package to update not found.");
                return;
            }

            // 현재 버전 확인
            String currentVersionPattern = "<version>([^<]+)</version>";
            Pattern versionPattern = Pattern.compile(currentVersionPattern);
            Matcher versionMatcher = versionPattern.matcher(matcher.group(0));

            if (versionMatcher.find() && versionMatcher.group(1).equals(version)) {
                System.out.println("Update Fail: already latest version");
                return;
            }

            // 버전 업데이트
            String updatedDependency = matcher.group(1) + version + matcher.group(2);
            String newBlockContent = block.content.replace(matcher.group(0), updatedDependency);

            String newPomContent = pomContent.substring(0, block.contentStart) +
                    newBlockContent +
                    pomContent.substring(block.contentEnd);

            Files.writeString(MAVEN_PATH, newPomContent);

            if (validateAndResolve()) {
                System.out.println("Update Success: " + pkg + ":" + version);
                updateMetadataAfterUpdate(pkg, version); // 메타데이터 업데이트
                deleteBackup();
            } else {
                restoreFromBackup();
                System.out.println("Update Fail: Maven validation failed");
            }

        } catch (Exception e) {
            restoreFromBackup();
            DebugPrinter.print("pom.xml processing error: " + e.getMessage());
            System.exit(1);
        }
    }

    /**
     * 의존성 제거
     */
    @Override
    public void removeDependency(String pkg) {
        try {
            createBackup();
            String pomContent = Files.readString(MAVEN_PATH);

            DependenciesBlock block = findProjectDependenciesBlock(pomContent);
            if (block == null) {
                System.out.println("Delete Fail: <dependencies> block not found");
                return;
            }

            String[] parts = pkg.split(":");
            if (parts.length != 2) {
                System.out.println("Delete Fail: invalid package format. Use groupId:artifactId");
                return;
            }

            String groupId = parts[0];
            String artifactId = parts[1];

            // dependency 제거 패턴
            Pattern dependencyPattern = Pattern.compile(
                    "\\s*<dependency>\\s*\\n\\s*<groupId>" + Pattern.quote(groupId) + "</groupId>\\s*\\n\\s*" +
                            "<artifactId>" + Pattern.quote(artifactId) + "</artifactId>\\s*\\n\\s*" +
                            "<version>[^<]+</version>\\s*\\n\\s*</dependency>\\s*\\n?",
                    Pattern.DOTALL
            );

            Matcher matcher = dependencyPattern.matcher(block.content);
            if (!matcher.find()) {
                System.out.println("Delete Fail: package to remove not found.");
                return;
            }

            String newBlockContent = block.content.replace(matcher.group(0), "");
            String newPomContent = pomContent.substring(0, block.contentStart) +
                    newBlockContent +
                    pomContent.substring(block.contentEnd);

            Files.writeString(MAVEN_PATH, newPomContent);

            if (validateAndResolve()) {
                System.out.println("Delete Success: " + pkg);
                updateMetadataAfterRemove(pkg); // 메타데이터 업데이트
                deleteBackup();
            } else {
                restoreFromBackup();
                System.out.println("Delete Fail: Maven validation failed");
            }

        } catch (Exception e) {
            restoreFromBackup();
            DebugPrinter.print("pom.xml processing error: " + e.getMessage());
            System.exit(1);
        }
    }

    /**
     * 의존성 목록 출력
     */
    @Override
    public void listDependencies() {
        try {
            String pomContent = Files.readString(MAVEN_PATH);
            DependenciesBlock block = findProjectDependenciesBlock(pomContent);

            if (block == null) {
                System.out.println("=== Current dependencies ===");
                System.out.println("No dependencies found");
                return;
            }

            System.out.println("=== Current dependencies ===");

            // dependency 패턴으로 모든 의존성 찾기
            Pattern dependencyPattern = Pattern.compile(
                    "<dependency>\\s*\\n\\s*<groupId>([^<]+)</groupId>\\s*\\n\\s*" +
                            "<artifactId>([^<]+)</artifactId>\\s*\\n\\s*" +
                            "<version>([^<]+)</version>\\s*\\n\\s*</dependency>",
                    Pattern.DOTALL
            );

            Matcher matcher = dependencyPattern.matcher(block.content);
            while (matcher.find()) {
                String groupId = matcher.group(1);
                String artifactId = matcher.group(2);
                String version = matcher.group(3);
                System.out.println(" - " + groupId + ":" + artifactId + ":" + version);
            }

        } catch (IOException e) {
            DebugPrinter.print("pom.xml read error: " + e.getMessage());
        }
    }

    /**
     * 의존성 새로고침
     */
    @Override
    public void refreshDependencies() {
        try {
            String mvnCommand = getMavenCommand();

            ProcessBuilder builder = new ProcessBuilder(mvnCommand, "dependency:resolve", "--refresh-dependencies");
            builder.inheritIO();
            Process process = builder.start();
            int exitCode = process.waitFor();

            if (exitCode == 0) {
                System.out.println("Dependencies refreshed successfully.");
            } else {
                System.out.println("Dependency refresh failed.");
            }

        } catch (Exception e) {
            DebugPrinter.print("Dependency refresh error: " + e.getMessage());
        }
    }

    /**
     * 프로젝트 레벨의 dependencies 블록 찾기 (스택 기반 XML 파싱)
     */
    private DependenciesBlock findProjectDependenciesBlock(String pomContent) {
        Stack<String> tagStack = new Stack<>();

        // XML 태그를 순차적으로 파싱하면서 dependencies 위치 추적
        Pattern tagPattern = Pattern.compile("<(/?)([^>\\s]+)[^>]*>");
        Matcher tagMatcher = tagPattern.matcher(pomContent);

        while (tagMatcher.find()) {
            String tagName = tagMatcher.group(2);
            boolean isClosingTag = !tagMatcher.group(1).isEmpty();
            boolean isSelfClosing = tagMatcher.group(0).endsWith("/>");

            if (isClosingTag) {
                // 닫는 태그: 스택에서 제거
                if (!tagStack.isEmpty() && tagStack.peek().equals(tagName)) {
                    tagStack.pop();
                }
            } else if (!isSelfClosing) {
                // 여는 태그: 스택에 추가
                tagStack.push(tagName);

                // dependencies 태그를 발견했을 때
                if ("dependencies".equals(tagName)) {
                    // 현재 컨텍스트가 프로젝트 레벨인지 확인
                    if (isProjectLevelContext(tagStack)) {
                        // dependencies 블록 내용 추출
                        return extractDependenciesBlock(pomContent, tagMatcher.end());
                    }
                }
            }
        }

        return null;
    }

    /**
     * 현재 태그 스택이 프로젝트 레벨 dependencies 컨텍스트인지 확인
     */
    private boolean isProjectLevelContext(Stack<String> tagStack) {
        // project 태그가 있어야 하고
        if (!tagStack.contains("project")) {
            return false;
        }

        // plugin, dependencyManagement, pluginManagement 컨텍스트가 아니어야 함
        return !tagStack.contains("plugin") &&
                !tagStack.contains("dependencyManagement") &&
                !tagStack.contains("pluginManagement");
    }

    /**
     * dependencies 블록의 내용과 위치 정보 추출
     */
    private DependenciesBlock extractDependenciesBlock(String pomContent, int dependenciesStart) {
        // dependencies 태그 이후부터 </dependencies> 태그까지 찾기
        Pattern endPattern = Pattern.compile("\\n\\s*(</dependencies>)");
        Matcher endMatcher = endPattern.matcher(pomContent);

        if (endMatcher.find(dependenciesStart)) {
            int contentStart = dependenciesStart;
            int contentEnd = endMatcher.start();

            // dependencies 블록 내용 추출 (태그 제외)
            String content = pomContent.substring(contentStart, contentEnd);

            // 첫 번째 줄바꿈 제거 (dependencies 태그 바로 다음)
            if (content.startsWith("\n")) {
                content = content.substring(1);
                contentStart++;
            }

            // 들여쓰기 패턴 추출
            String indentation = extractIndentation(content);

            return new DependenciesBlock(contentStart, contentEnd, content, indentation);
        }

        return null;
    }

    /**
     * 기존 들여쓰기 패턴 추출
     */
    private String extractIndentation(String dependenciesContent) {
        Pattern pattern = Pattern.compile("^(\\s+)<", Pattern.MULTILINE);
        Matcher matcher = pattern.matcher(dependenciesContent);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return "        "; // 기본 8칸 들여쓰기
    }

    /**
     * 의존성 존재 여부 확인
     */
    private boolean isDependencyExists(String dependenciesContent, String pkg) {
        String[] parts = pkg.split(":");
        if (parts.length != 2) return false;

        String groupId = parts[0];
        String artifactId = parts[1];

        Pattern pattern = Pattern.compile(
                "<groupId>" + Pattern.quote(groupId) + "</groupId>\\s*\\n\\s*" +
                        "<artifactId>" + Pattern.quote(artifactId) + "</artifactId>",
                Pattern.DOTALL
        );

        return pattern.matcher(dependenciesContent).find();
    }

    /**
     * dependency XML 생성
     */
    private String generateDependencyXml(String pkg, String version, String indentation) {
        String[] parts = pkg.split(":");
        String groupId = parts[0];
        String artifactId = parts[1];

        return String.format("""
                        %s<dependency>
                        %s    <groupId>%s</groupId>
                        %s    <artifactId>%s</artifactId>
                        %s    <version>%s</version>
                        %s</dependency>
                        """,
                indentation, indentation, groupId,
                indentation, artifactId,
                indentation, version,
                indentation);
    }

    /**
     * Maven 명령어 결정 (`./mvnw` or `mvnw.cmd` or `mvn`)
     */
    private String getMavenCommand() {
        String os = System.getProperty("os.name").toLowerCase();
        boolean isWindows = os.contains("win");

        String wrapperCommand = isWindows ? "mvnw.cmd" : "./mvnw";
        File wrapperFile = new File(wrapperCommand);

        if (wrapperFile.exists()) {
            if (!isWindows && !wrapperFile.canExecute()) {
                try {
                    ProcessBuilder chmodBuilder = new ProcessBuilder("chmod", "+x", wrapperCommand);
                    chmodBuilder.inheritIO().start().waitFor();
                } catch (Exception e) {
                    DebugPrinter.debug("Failed to set execute permission: " + e.getMessage());
                }
            }
            return wrapperCommand;
        }

        return "mvn";
    }

    /**
     * Maven 검증 및 의존성 다운로드
     */
    private boolean validateAndResolve() {
        try {
            String mvnCommand = getMavenCommand();

            // 1. 검증
            ProcessBuilder validateBuilder = new ProcessBuilder(mvnCommand, "validate");
            Process validateProcess = validateBuilder.start();
            if (validateProcess.waitFor() != 0) {
                return false;
            }

            // 2. 의존성 다운로드
            ProcessBuilder resolveBuilder = new ProcessBuilder(mvnCommand, "dependency:resolve");
            Process resolveProcess = resolveBuilder.start();
            return resolveProcess.waitFor() == 0;

        } catch (Exception e) {
            DebugPrinter.debug("Maven validation/resolve failed: " + e.getMessage());
            return false;
        }
    }

    /**
     * 백업 파일 생성
     */
    private void createBackup() throws IOException {
        Path backupPath = Paths.get(MAVEN_FILE + BACKUP_SUFFIX);
        Files.copy(MAVEN_PATH, backupPath, StandardCopyOption.REPLACE_EXISTING);
    }

    /**
     * 백업에서 복원
     */
    private void restoreFromBackup() {
        try {
            Path backupPath = Paths.get(MAVEN_FILE + BACKUP_SUFFIX);
            if (Files.exists(backupPath)) {
                Files.move(backupPath, MAVEN_PATH, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            DebugPrinter.print("Failed to restore from backup: " + e.getMessage());
        }
    }

    /**
     * 백업 파일 삭제
     */
    private void deleteBackup() {
        try {
            Path backupPath = Paths.get(MAVEN_FILE + BACKUP_SUFFIX);
            Files.deleteIfExists(backupPath);
        } catch (IOException e) {
            DebugPrinter.debug("Failed to delete backup: " + e.getMessage());
        }
    }

    /**
     * Dependencies 블록 정보를 담는 내부 클래스
     *
     * @param contentStart <dependencies> 태그 다음 위치
     * @param contentEnd   </dependencies> 태그 이전 위치
     * @param content      블록 내부 내용
     * @param indentation  들여쓰기 패턴
     */
    private record DependenciesBlock(int contentStart, int contentEnd, String content, String indentation) { }

    /**
     * 의존성 추가 후 메타데이터 업데이트
     */
    private void updateMetadataAfterAdd(String pkg, String version) {
        try {
            ProjectMetadata metadata = metadataService.getMetadata();
            String[] parts = pkg.split(":");

            if (parts.length == 2) {
                Dependency newDep = Dependency.builder()
                        .groupId(parts[0])
                        .artifactId(parts[1])
                        .version(version)
                        .scope("compile")  // Maven 기본 scope
                        .optional(false)
                        .build();

                metadata.getDependencies().add(newDep);
                metadataService.setMetadata(metadata);
                DebugPrinter.debug("Metadata updated: added " + pkg + ":" + version);
            }

        } catch (Exception e) {
            DebugPrinter.debug("Failed to update metadata after add: " + e.getMessage());
            // 메타데이터 업데이트 실패해도 pom.xml 변경은 유지
        }
    }

    /**
     * 의존성 업데이트 후 메타데이터 동기화
     */
    private void updateMetadataAfterUpdate(String pkg, String version) {
        try {
            ProjectMetadata metadata = metadataService.getMetadata();
            String[] parts = pkg.split(":");

            if (parts.length == 2) {
                String groupId = parts[0];
                String artifactId = parts[1];

                // 기존 dependency 찾아서 버전 업데이트
                metadata.getDependencies().stream()
                        .filter(d -> groupId.equals(d.getGroupId()) && artifactId.equals(d.getArtifactId()))
                        .findFirst()
                        .ifPresentOrElse(
                                dep -> {
                                    dep.setVersion(version);
                                    DebugPrinter.debug("Metadata updated: " + pkg + " version changed to " + version);
                                },
                                () -> {
                                    // 메타데이터에 없으면 새로 추가 (pom.xml과 동기화)
                                    Dependency newDep = Dependency.builder()
                                            .groupId(groupId)
                                            .artifactId(artifactId)
                                            .version(version)
                                            .scope("compile")
                                            .optional(false)
                                            .build();
                                    metadata.getDependencies().add(newDep);
                                    DebugPrinter.debug("Metadata updated: added missing " + pkg + ":" + version);
                                }
                        );

                metadataService.setMetadata(metadata);
            }

        } catch (Exception e) {
            DebugPrinter.debug("Failed to update metadata after update: " + e.getMessage());
        }
    }

    /**
     * 의존성 제거 후 메타데이터 동기화
     */
    private void updateMetadataAfterRemove(String pkg) {
        try {
            ProjectMetadata metadata = metadataService.getMetadata();
            String[] parts = pkg.split(":");

            if (parts.length == 2) {
                String groupId = parts[0];
                String artifactId = parts[1];

                // 해당 dependency 제거
                boolean removed = metadata.getDependencies().removeIf(d ->
                        groupId.equals(d.getGroupId()) && artifactId.equals(d.getArtifactId()));

                if (removed) {
                    metadataService.setMetadata(metadata);
                    DebugPrinter.debug("Metadata updated: removed " + pkg);
                } else {
                    DebugPrinter.debug("Dependency not found in metadata: " + pkg);
                }
            }

        } catch (Exception e) {
            DebugPrinter.debug("Failed to update metadata after remove: " + e.getMessage());
        }
    }

    public static void main(String[] args) {

    }
}