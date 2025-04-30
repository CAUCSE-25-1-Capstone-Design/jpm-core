package jpm.core;

import jpm.entity.ProjectMetadata;

import java.util.List;
import java.util.Map;

public interface BuildApiAdaptor {

    /**
     * 프로젝트 빌드 실행
     *
     * @param projectMetadata 프로젝트 메타데이터
     * @param options 빌드 옵션 (예: skip tests, verbose 등)
     * @return 빌드 성공 여부
     */
    boolean build(ProjectMetadata projectMetadata, Map<String, String> options);

    /**
     * 프로젝트 테스트 실행
     *
     * @param projectMetadata 프로젝트 메타데이터
     * @param options 테스트 옵션 (예: 특정 테스트만 실행, 태그 등)
     * @return 테스트 성공 여부
     */
    boolean test(ProjectMetadata projectMetadata, Map<String, String> options);

    /**
     * 프로젝트 애플리케이션 실행
     *
     * @param projectMetadata 프로젝트 메타데이터
     * @param mainClass 실행할 메인 클래스 (null이면 자동 탐지)
     * @param args 실행 인자
     * @return 실행 성공 여부
     */
    boolean run(ProjectMetadata projectMetadata, String mainClass, List<String> args);

    /**
     * 프로젝트 생성물 정리
     *
     * @param projectMetadata 프로젝트 메타데이터
     * @return 클린 성공 여부
     */
    boolean clean(ProjectMetadata projectMetadata);

    /**
     * 프로젝트가 사용 중인 하위 빌드 도구 버전 조회
     *
     * @param projectMetadata 프로젝트 메타데이터
     * @return 빌드 도구 버전 정보
     */
    String getToolVersion(ProjectMetadata projectMetadata);

    /**
     * 이 어댑터가 주어진 프로젝트 메타데이터에 적용 가능한지 확인
     *
     * @param projectMetadata 프로젝트 메타데이터
     * @return 적용 가능 여부
     */
    boolean isApplicable(ProjectMetadata projectMetadata);

    // 배포 (고려)

}
