package service.metadata.Extractor;

import com.fasterxml.jackson.databind.ObjectMapper;
import entity.Dependency;
import entity.ProjectMetadata;
import enums.BuildToolType;
import dev.DebugPrinter;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.namespace.NamespaceContext;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactory;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Maven 프로젝트의 메타데이터를 추출하는 클래스
 * pom.xml 파일을 파싱하여 정보를 추출함
 */
public class MavenMetadataExtractor implements MetadataExtractor {

    @Override
    public ProjectMetadata extract(Path projectRoot) {
        Path pomFile = projectRoot.resolve("pom.xml");

        if (!Files.exists(pomFile)) {
            throw new RuntimeException("pom.xml 파일을 찾을 수 없습니다: " + pomFile);
        }

        try {
            // DOM 파서 설정
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
//            factory.setNamespaceAware(true); // 네임스페이스 인식 활성화
            factory.setNamespaceAware(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document document = builder.parse(pomFile.toFile());

            // XPath 설정
            XPath xpath = XPathFactory.newInstance().newXPath();

            // 프로젝트 기본 정보 추출
            String groupId = getXPathValue(xpath, document, "/project/groupId");
            if (groupId == null) {
                // 부모로부터 상속된 경우
                groupId = getXPathValue(xpath, document, "/project/parent/groupId");
            }

            String artifactId = getXPathValue(xpath, document, "/project/artifactId");
            if (artifactId == null) {
                artifactId = getXPathValue(xpath, document, "/project/parent/artifactId");
            }

            String version = getXPathValue(xpath, document, "/project/version");
            if (version == null) {
                // 부모로부터 상속된 경우
                version = getXPathValue(xpath, document, "/project/parent/version");
            }

            // Java 버전 추출 - properties에서 여러 패턴 시도
            String javaVersion = getXPathValue(xpath, document, "/project/properties/maven.compiler.source");
            if (javaVersion == null) {
                javaVersion = getXPathValue(xpath, document, "/project/properties/java.version");
            }
            if (javaVersion == null) {
                javaVersion = getXPathValue(xpath, document, "/project/properties/maven.compiler.target");
            }
            if (javaVersion == null) {
                // 기본값 설정
                javaVersion = "1.8";
            }

            // 소스 및 출력 디렉토리 추출
            String sourceDirectory = getXPathValue(xpath, document, "/project/build/sourceDirectory");
            if (sourceDirectory == null) {
                // Maven 기본 규칙 적용
                sourceDirectory = "src/main/java";
            }

            String testSourceDirectory = getXPathValue(xpath, document, "/project/build/testSourceDirectory");
            if (testSourceDirectory == null) {
                // Maven 기본 규칙 적용
                testSourceDirectory = "src/test/java";
            }

            String outputDirectory = getXPathValue(xpath, document, "/project/build/outputDirectory");
            if (outputDirectory == null) {
                // Maven 기본 규칙 적용
                outputDirectory = "target/classes";
            }

            List<Path> sourceDirectories = new ArrayList<>();
            sourceDirectories.add(projectRoot.resolve(sourceDirectory));
            // 리소스 디렉토리 추가
            sourceDirectories.add(projectRoot.resolve("src/main/resources"));

            List<Path> testDirectories = new ArrayList<>();
            testDirectories.add(projectRoot.resolve(testSourceDirectory));
            // 테스트 리소스 디렉토리 추가
            testDirectories.add(projectRoot.resolve("src/test/resources"));

            // 의존성 추출
            List<Dependency> dependencies = extractDependencies(xpath, document);

            // 커스텀 설정 추출
            Map<String, String> customSettings = extractCustomSettings(xpath, document);

            // 프로젝트 메타데이터 빌드
            ProjectMetadata metadata = ProjectMetadata.builder()
                    .buildToolType(BuildToolType.MAVEN)
                    .projectRootPath(projectRoot)
                    .buildFilePath(pomFile)
                    .sourceDirectories(sourceDirectories)
                    .testDirectories(testDirectories)
                    .outputDirectory(projectRoot.resolve(outputDirectory))
                    .projectName(artifactId)
                    .projectGroup(groupId)
                    .projectVersion(version)
                    .javaVersion(javaVersion)
                    .dependencies(dependencies)
                    .customSettings(customSettings)
                    .build();
            DebugPrinter.debug(metadata.toString());
            return metadata;

        } catch (ParserConfigurationException | SAXException | IOException | XPathExpressionException e) {
            throw new RuntimeException("pom.xml 파싱 중 오류 발생", e);
        }
    }

    @Override
    public boolean isApplicable(Path projectRoot) {
        return Files.exists(projectRoot.resolve("pom.xml"));
    }

    /**
     * XPath를 사용하여 문서에서 텍스트 값을 추출합니다.
     */
    private String getXPathValue(XPath xpath, Document document, String expression) throws XPathExpressionException {
        Node node = (Node) xpath.evaluate(expression, document, XPathConstants.NODE);
        return node != null ? node.getTextContent().trim() : null;
    }

    /**
     * 의존성 목록을 추출합니다.
     */
    private List<Dependency> extractDependencies(XPath xpath, Document document) throws XPathExpressionException {
        List<Dependency> dependencies = new ArrayList<>();

        NodeList dependencyNodes = (NodeList) xpath.evaluate("/project/dependencies/dependency", document, XPathConstants.NODESET);

        for (int i = 0; i < dependencyNodes.getLength(); i++) {
            Element depElement = (Element) dependencyNodes.item(i);

            String groupId = getElementTextContent(depElement, "groupId");
            String artifactId = getElementTextContent(depElement, "artifactId");
            String version = getElementTextContent(depElement, "version");
            String scope = getElementTextContent(depElement, "scope");
            if (scope == null) {
                scope = "compile"; // 기본 스코프
            }

            String optionalText = getElementTextContent(depElement, "optional");
            boolean optional = "true".equalsIgnoreCase(optionalText);

            Dependency dependency = Dependency.builder()
                    .groupId(groupId)
                    .artifactId(artifactId)
                    .version(version)
                    .scope(scope)
                    .optional(optional)
                    .build();

            dependencies.add(dependency);
        }

        return dependencies;
    }

    /**
     * 커스텀 설정을 추출합니다 (properties 섹션 등).
     */
    private Map<String, String> extractCustomSettings(XPath xpath, Document document) throws XPathExpressionException {
        Map<String, String> customSettings = new HashMap<>();

        NodeList propertyNodes = (NodeList) xpath.evaluate("/project/properties/*", document, XPathConstants.NODESET);

        for (int i = 0; i < propertyNodes.getLength(); i++) {
            Element property = (Element) propertyNodes.item(i);
            customSettings.put("property." + property.getNodeName(), property.getTextContent().trim());
        }

        return customSettings;
    }

    /**
     * 엘리먼트에서 자식 엘리먼트의 텍스트 내용을 가져옵니다.
     */
    private String getElementTextContent(Element parent, String childName) {
        NodeList nodes = parent.getElementsByTagName(childName);
        if (nodes.getLength() > 0) {
            return nodes.item(0).getTextContent().trim();
        }
        return null;
    }

    // 테스트 메서드
    public static void main(String[] args) {
        System.out.println("MavenMetadataExtractor test");
        System.out.println("args = " + Arrays.toString(args));

        MavenMetadataExtractor extractor = new MavenMetadataExtractor();
        Path projectRoot = args.length > 0
                ? Path.of(System.getProperty("user.dir")).resolve(args[0])
                : Path.of(System.getProperty("user.dir"));

        boolean isApplicable = extractor.isApplicable(projectRoot);
        System.out.println("projectRoot: " + projectRoot);
        System.out.println("isApplicable: " + isApplicable);

        if (isApplicable) {
            System.out.println("Extracting metadata...");
            try {
                ProjectMetadata metadata = extractor.extract(projectRoot);
                System.out.println("=== extract complete ===");
                System.out.println("Project Name: " + metadata.getProjectName());
                System.out.println("Project Group: " + metadata.getProjectGroup());
                System.out.println("Project Version: " + metadata.getProjectVersion());
                System.out.println("Java Version: " + metadata.getJavaVersion());
                System.out.println("Dependencies Count: " + metadata.getDependencies().size());

                // 처음 몇 개 의존성 출력
                System.out.println("=== First 5 Dependencies ===");
                metadata.getDependencies().stream()
                        .limit(5)
                        .forEach(dep -> System.out.println("- " + dep.getGroupId() + ":" + dep.getArtifactId() +
                                (dep.getVersion() != null ? ":" + dep.getVersion() : "")));

                ObjectMapper mapper = new ObjectMapper();
                Path testPath = projectRoot.resolve(".maven-metadata-test");
                mapper.writeValue(testPath.toFile(), metadata);
            } catch (Exception e) {
                System.err.println("Error extracting metadata: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
}