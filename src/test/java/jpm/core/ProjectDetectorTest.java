package jpm.core;

import service.projectDetect.ProjectDetector;
import enums.BuildToolType;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Paths;


class ProjectDetectorTest {
    @Test
    public void test() {
        System.out.println("ProjectDetector 테스트 시작...");

        // ProjectDetector 인스턴스 생성
        ProjectDetector detector = new ProjectDetector();

        // 현재 디렉토리 경로 출력
        File currentDir = Paths.get("").toAbsolutePath().toFile();
        System.out.println("현재 디렉토리: " + currentDir.getAbsolutePath());

        // 현재 디렉토리의 파일 목록 출력 (디버깅용)
        System.out.println("\n현재 디렉토리의 파일 목록:");
        File[] files = currentDir.listFiles();
        if (files != null) {
            for (File file : files) {
                System.out.println(" - " + file.getName() + (file.isDirectory() ? " (디렉토리)" : " (파일)"));
            }
        }

        // 빌드 도구 감지
        System.out.println("\n빌드 도구 감지 결과:");
        BuildToolType buildToolType = detector.detectBuildTool();
        System.out.println("감지된 빌드 도구: " + buildToolType);

        // 빌드 도구별 분기 처리 예시
        System.out.println("\n빌드 도구별 처리 예시:");
        switch (buildToolType) {
            case MAVEN:
                System.out.println("Maven 프로젝트를 위한 처리 실행...");
                System.out.println("mvn clean install 명령어를 실행할 수 있습니다.");
                break;

            case GRADLE:
                System.out.println("Gradle 프로젝트를 위한 처리 실행...");
                System.out.println("gradle build 명령어를 실행할 수 있습니다.");
                break;

            case ANT:
                System.out.println("Ant 프로젝트를 위한 처리 실행...");
                System.out.println("ant build 명령어를 실행할 수 있습니다.");
                break;

            case IDE_INTELLIJ:
                System.out.println("IntelliJ 프로젝트를 위한 처리 실행...");
                System.out.println("IntelliJ 특화 빌드 처리를 실행할 수 있습니다.");
                break;

            case IDE_ECLIPSE:
                System.out.println("Eclipse 프로젝트를 위한 처리 실행...");
                System.out.println("Eclipse 특화 빌드 처리를 실행할 수 있습니다.");
                break;

            case UNKNOWN:
            default:
                System.out.println("알 수 없는 프로젝트 유형입니다.");
                System.out.println("기본 Java 컴파일러를 사용한 빌드를 시도할 수 있습니다.");
                break;
        }

        System.out.println("\nProjectDetector 테스트 완료!");
    }
}