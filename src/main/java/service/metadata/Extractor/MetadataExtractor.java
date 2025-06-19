package service.metadata.Extractor;

import entity.ProjectMetadata;

import java.nio.file.Path;

/**
 * 다양한 빌드 도구에서 프로젝트 메타데이터를 추출하기 위한 인터페이스
 * 빌드 도구마다 다른 구현체를 제공하여 전략 패턴 구현
 */
public interface MetadataExtractor {

    /**
     * 프로젝트 루트 디렉토리를 기반으로 프로젝트 메타데이터를 추출합니다.
     *
     * @param projectRoot 프로젝트 루트 디렉토리 경로
     * @return 추출된 프로젝트 메타데이터
     */
    ProjectMetadata extract(Path projectRoot);

    /**
     * 이 추출기가 지정된 프로젝트 루트에 적용 가능한지 확인합니다.
     *
     * @param projectRoot 프로젝트 루트 디렉토리 경로
     * @return 적용 가능 여부
     */
    boolean isApplicable(Path projectRoot);
}