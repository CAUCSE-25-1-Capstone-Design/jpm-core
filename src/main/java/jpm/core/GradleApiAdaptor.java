package jpm.core;

import jpm.entity.ProjectMetadata;

import java.util.List;
import java.util.Map;

public class GradleApiAdaptor implements BuildApiAdaptor {
    /**
     * 프로젝트 빌드 실행
     *
     * @param projectMetadata 프로젝트 메타데이터
     * @param options         빌드 옵션 (예: skip tests, verbose 등)
     * @return 빌드 성공 여부
     */
    @Override
    public boolean build(ProjectMetadata projectMetadata, Map<String, String> options) {

//        String buildTool = projectMetadata.getBuildToopType();  // "gradle"일 것으로 예상
//        if (!"gradle".equalsIgnoreCase(buildTool)) {
//            System.out.println("지원하지 않는 빌드 툴입니다: " + buildTool);
//            return false;
//        }
//
//        try {
//            // gradlew 파일 존재 여부 확인
//            File gradlew = new File("gradlew");
//            String command;
//
//            if (gradlew.exists() && gradlew.canExecute()) {
//                command = "./gradlew build";
//            } else {
//                command = "gradle build";
//            }
//
//            // 옵션 처리
//            if (options != null) {
//                if ("true".equalsIgnoreCase(options.get("skipTests"))) {
//                    command += " -x test";
//                }
//                if ("true".equalsIgnoreCase(options.get("verbose"))) {
//                    command += " --info";
//                }
//            }
//
//            ProcessBuilder builder = new ProcessBuilder(command.split(" "));
//            builder.redirectErrorStream(true);
//            builder.directory(new File(".")); // 현재 디렉토리 기준
//            Process process = builder.start();
//
//            // 빌드 로그 출력
//            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
//                String line;
//                while ((line = reader.readLine()) != null) {
//                    System.out.println(line);
//                }
//            }
//
//            int exitCode = process.waitFor();
//            return exitCode == 0;
//
//        } catch (Exception e) {
//            System.err.println("빌드 실패: " + e.getMessage());
//            return false;
//        }
        return false;
    }

    /**
     * 프로젝트 테스트 실행
     *
     * @param projectMetadata 프로젝트 메타데이터
     * @param options         테스트 옵션 (예: 특정 테스트만 실행, 태그 등)
     * @return 테스트 성공 여부
     */
    @Override
    public boolean test(ProjectMetadata projectMetadata, Map<String, String> options) {
        return false;
    }

    /**
     * 프로젝트 애플리케이션 실행
     *
     * @param projectMetadata 프로젝트 메타데이터
     * @param mainClass       실행할 메인 클래스 (null이면 자동 탐지)
     * @param args            실행 인자
     * @return 실행 성공 여부
     */
    @Override
    public boolean run(ProjectMetadata projectMetadata, String mainClass, List<String> args) {
        return false;
    }

    /**
     * 프로젝트 생성물 정리
     *
     * @param projectMetadata 프로젝트 메타데이터
     * @return 클린 성공 여부
     */
    @Override
    public boolean clean(ProjectMetadata projectMetadata) {
        return false;
    }

    /**
     * 프로젝트가 사용 중인 하위 빌드 도구 버전 조회
     *
     * @param projectMetadata 프로젝트 메타데이터
     * @return 빌드 도구 버전 정보
     */
    @Override
    public String getToolVersion(ProjectMetadata projectMetadata) {
        return null;
    }

    /**
     * 이 어댑터가 주어진 프로젝트 메타데이터에 적용 가능한지 확인
     *
     * @param projectMetadata 프로젝트 메타데이터
     * @return 적용 가능 여부
     */
    @Override
    public boolean isApplicable(ProjectMetadata projectMetadata) {
        return false;
    }
}
