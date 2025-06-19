package service.metadata;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import entity.ProjectMetadata;

import java.io.File;
import java.nio.file.Path;
import dev.DebugPrinter;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * 프로젝트 메타데이터 관리 클래스
 */
public class MetadataService {
    
    private static MetadataService instance; // 싱글톤 서비스 인스턴스 - MetadataService.getInstance().getMetadata()로 호출
    private static final String METADATA_FILENAME = ".jpm-metadata";
    
    private ProjectMetadata metadata; // 메모리에 로드된 메타데이터
    private final ObjectMapper objectMapper;
    

    /**
     * 생성자 - private으로 선언하여 외부에서 인스턴스화 방지
     */
    private MetadataService() {
        objectMapper = new ObjectMapper()
                .enable(SerializationFeature.INDENT_OUTPUT)
                .registerModule(new JavaTimeModule());
    }

    /**
     * 싱글톤 인스턴스를 반환하는 메서드
     *
     * @return MetadataService 인스턴스
     */
    public static synchronized MetadataService getInstance() {
        if (instance == null) {
            instance = new MetadataService();
        }
        return instance;
    }

    /**
     * 현재 디렉토리의 메타데이터를 로드합니다.
     * 파일이 존재하지 않으면 FileNotFoundException을 던집니다.
     *
     * @throws IOException 파일 읽기/파싱 중 오류 발생 시
     */
    public void loadMetadata() throws IOException {
        loadMetadata(Paths.get(""));
    }

    /**
     * 지정된 디렉토리의 메타데이터를 로드합니다.
     *
     * @param projectRoot 프로젝트 루트 디렉토리
     * @throws IOException 파일 읽기/파싱 중 오류 발생 시
     */
    public void loadMetadata(Path projectRoot) throws IOException {
        Path metadataPath = projectRoot.resolve(METADATA_FILENAME);

        if (!Files.exists(metadataPath)) {
            throw new FileNotFoundException("메타데이터 파일을 찾을 수 없습니다: " + metadataPath);
        }

        metadata = objectMapper.readValue(metadataPath.toFile(), ProjectMetadata.class);
        DebugPrinter.debug("메타데이터 로드 완료: " + metadataPath);
    }

    /**
     * 현재 메타데이터를 파일에 저장합니다.
     *
     * @throws IOException 파일 쓰기 중 오류 발생 시
     * @throws IllegalStateException 메타데이터가 로드되지 않은 경우
     */
    public void saveMetadata() throws IOException {
        if (metadata == null) {
            throw new IllegalStateException("저장할 메타데이터가 없습니다. 먼저 메타데이터를 로드하거나 설정하세요.");
        }

        saveMetadata(metadata.getProjectRootPath());
    }

    /**
     * 지정된 디렉토리에 현재 메타데이터를 저장합니다.
     *
     * @param projectRoot 프로젝트 루트 디렉토리
     * @throws IOException 파일 쓰기 중 오류 발생 시
     * @throws IllegalStateException 메타데이터가 로드되지 않은 경우
     */
    public void saveMetadata(Path projectRoot) throws IOException {
        if (metadata == null) {
            throw new IllegalStateException("저장할 메타데이터가 없습니다. 먼저 메타데이터를 로드하거나 설정하세요.");
        }

        Path metadataPath = projectRoot.resolve(METADATA_FILENAME);
        objectMapper.writeValue(metadataPath.toFile(), metadata);
        DebugPrinter.debug("메타데이터 저장 완료: " + metadataPath);
    }

    /**
     * 현재 메타데이터 객체를 반환합니다.
     *
     * @return 현재 메타데이터 객체
     * @throws IllegalStateException 메타데이터가 로드되지 않은 경우
     */
    public ProjectMetadata getMetadata() {
        if (metadata == null) {
            throw new IllegalStateException("메타데이터가 로드되지 않았습니다. 먼저 loadMetadata()를 호출하세요.");
        }
        return metadata;
    }

    /**
     * 메타데이터 객체를 설정합니다.
     * 변경 사항은 즉시 파일에 반영됩니다.
     *
     * @param metadata 새로운 메타데이터 객체
     * @throws IOException 파일 쓰기 중 오류 발생 시
     */
    public void setMetadata(ProjectMetadata metadata) throws IOException {
        if (metadata == null) {
            throw new IllegalArgumentException("메타데이터는 null이 될 수 없습니다.");
        }

        this.metadata = metadata;

        // 변경 사항 즉시 파일에 반영
        saveMetadata();
    }

    /**
     * 메타데이터 객체가 로드되었는지 확인합니다.
     *
     * @return 메타데이터 로드 여부
     */
    public boolean isMetadataLoaded() {
        return metadata != null;
    }

    /**
     * 메타데이터 파일이 존재하는지 확인합니다.
     *
     * @param projectRoot 프로젝트 루트 디렉토리
     * @return 메타데이터 파일 존재 여부
     */
    public boolean metadataFileExists(Path projectRoot) {
        Path metadataPath = projectRoot.resolve(METADATA_FILENAME);
        return Files.exists(metadataPath);
    }

    /**
     * 현재 디렉토리에 메타데이터 파일이 존재하는지 확인합니다.
     *
     * @return 메타데이터 파일 존재 여부
     */
    public boolean metadataFileExists() {
        return metadataFileExists(Paths.get(""));
    }

    /**
     * 메타데이터를 초기화합니다.
     * 기존 메타데이터는 삭제됩니다.
     */
    public void resetMetadata() {
        try {
            metadata = null;
            deleteMetadataFile();
            DebugPrinter.debug("메타데이터가 초기화되었습니다.");
        } catch (Exception e) {
            DebugPrinter.info("메타데이타 파일 삭제에 실패하였습니다.");
        }
    }

    /**
     * 메타데이터 파일을 삭제합니다.
     *
     * @param projectRoot 프로젝트 루트 디렉토리
     * @return 삭제 성공 여부
     * @throws IOException 파일 삭제 중 오류 발생 시
     */
    public boolean deleteMetadataFile(Path projectRoot) throws IOException {
        Path metadataPath = projectRoot.resolve(METADATA_FILENAME);

        if (Files.exists(metadataPath)) {
            Files.delete(metadataPath);
            resetMetadata();
            return true;
        }

        return false;
    }

    /**
     * 현재 디렉토리의 메타데이터 파일을 삭제합니다.
     *
     * @return 삭제 성공 여부
     * @throws IOException 파일 삭제 중 오류 발생 시
     */
    public boolean deleteMetadataFile() throws IOException {
        return deleteMetadataFile(Paths.get(""));
    }

    /**
     * 메타데이터가 유효한지 검증합니다.
     * 필수 필드가 비어있지 않은지 확인합니다.
     *
     * @param metadata 검증할 메타데이터
     * @return 유효성 여부
     */
    public boolean validateMetadata(ProjectMetadata metadata) {
        if (metadata == null) {
            return false;
        }

        // 필수 필드 검증
        return metadata.getProjectRootPath() != null &&
                metadata.getBuildToolType() != null;
    }

    public boolean updateMetadataFile(String key, String newValue) {
        try {
            // .jpm-metadata 파일 읽기
            File metadataFile = new File(METADATA_FILENAME);
            if (!metadataFile.exists()) {
                System.err.println("파일을 찾을 수 없습니다: " + ".jpm-metadata");
                return false;
            }

            // JSON 파싱
            ObjectMapper mapper = new ObjectMapper();
            JsonNode rootNode = mapper.readTree(metadataFile);

            // "mainClass" 노드를 찾아서 값 수정
            JsonNode mainClassNode = rootNode.path(key);
            if (!mainClassNode.isMissingNode()) {
                // mainClass 값 수정
                ((ObjectNode) rootNode).put(key, newValue);

                // 수정된 JSON 파일로 다시 저장
                mapper.writerWithDefaultPrettyPrinter().writeValue(metadataFile, rootNode);
                return true;
            } else {
                System.err.println("\"" + key + "\" 항목을 찾을 수 없습니다.");
                return false;
            }

        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }
}