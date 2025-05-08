package jpm.entity;

import jpm.enums.BuildToolType;
import lombok.*;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 프로젝트 메타데이터 - 메모리에 두고 꺼내쓰는 용 */
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Data
@ToString
public class ProjectMetadata {
    // 생각나는 대로 나열해봄
    // todo 파일에 저장하기 (.jpm/config.json 등)
    private BuildToolType buildToolType;        // 빌드 도구 유형
    private String mainClass;                   // 진입점 포함한 클래스
    private Path projectRootPath;               // 프로젝트 루트 디렉토리
    private Path buildFilePath;                 // 빌드 파일 경로(pom.xml, build.gradle 등)
    @Builder.Default
    private List<Path> sourceDirectories = new ArrayList<>();       // 소스 코드 디렉토리
    @Builder.Default
    private List<Path> testDirectories = new ArrayList<>();         // 테스트 디렉토리
    private Path outputDirectory;               // 컴파일된 출력물 디렉토리
    private String projectName;                 // 프로젝트 이름
    private String projectGroup;                // 프로젝트 그룹
    private String projectVersion;              // 프로젝트 버전
    private String javaVersion;                 // 자바 버전
    private Path jdkPath;                       // 사용 중인 jdk 경로
    @Builder.Default
    private List<Dependency> dependencies = new ArrayList<>();              // 프로젝트 의존성 목록
    private Map<String, String> customSettings; // 도구별 특수 설정
}
