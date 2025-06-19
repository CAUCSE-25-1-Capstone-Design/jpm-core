package service.projectDetect;


import enums.BuildToolType;
import dev.DebugPrinter;

import java.io.File;
import java.nio.file.Paths;

/** 프로젝트 디렉토리 검사해서 빌드 도구 유형 탐지 */
public class ProjectDetector {
    /**
     * 현재 디렉토리를 검사하여 사용 중인 빌드 도구 유형을 감지함. <br>
     * 루트 디렉토리에서 호출했다고 가정.
     *
     * @return 감지된 빌드 도구 유형
     */
    public BuildToolType detectBuildTool() {
        // 현재 디렉토리 가져오기
        File currentDir = Paths.get("").toAbsolutePath().toFile();
        DebugPrinter.debug("ProjectDetector: currentDir = " + currentDir);

        // Gradle 확인
        if (new File(currentDir, "build.gradle").exists() ||
                new File(currentDir, "build.gradle.kts").exists()) {
            return BuildToolType.GRADLE;
        }

        // Maven 확인
        if (new File(currentDir, "pom.xml").exists()) {
            return BuildToolType.MAVEN;
        }

        // Ant 확인
        if (new File(currentDir, "build.xml").exists()) {
            return BuildToolType.ANT;
        }

        // IntelliJ 프로젝트 확인
        if (new File(currentDir, ".idea").exists()) {
            return BuildToolType.IDE_INTELLIJ;
        }

        // Eclipse 프로젝트 확인
        if (new File(currentDir, ".project").exists() ||
                new File(currentDir, ".classpath").exists()) {
            return BuildToolType.IDE_ECLIPSE;
        }

        // 감지 실패
        return BuildToolType.UNKNOWN;
    }
}
