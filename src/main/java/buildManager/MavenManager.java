package buildManager;

import org.w3c.dom.*;
import javax.xml.parsers.*;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.*;

public class MavenManager {
    private static final String POM_FILE = "pom.xml";

    public void addDependency(String groupId, String artifactId, String version) {
        try {
            Document doc = loadPom();
            Node dependenciesNode = getOrCreateDependenciesNode(doc);

            // 중복 체크
            if (findDependency(doc, groupId, artifactId) != null) {
                System.out.println("이미 존재하는 패키지입니다.");
                return;
            }

            Element dependency = doc.createElement("dependency");

            Element g = doc.createElement("groupId");
            g.setTextContent(groupId);
            Element a = doc.createElement("artifactId");
            a.setTextContent(artifactId);
            Element v = doc.createElement("version");
            v.setTextContent(version);

            dependency.appendChild(g);
            dependency.appendChild(a);
            dependency.appendChild(v);

            dependenciesNode.appendChild(dependency);

            writePom(doc);
            System.out.println("패키지가 추가되었습니다: " + groupId + ":" + artifactId + ":" + version);
        } catch (Exception e) {
            System.err.println("pom.xml 처리 오류: " + e.getMessage());
        }
    }

    public void updateDependency(String groupId, String artifactId, String version) {
        try {
            Document doc = loadPom();
            Element dependency = findDependency(doc, groupId, artifactId);

            if (dependency != null) {
                NodeList children = dependency.getChildNodes();
                for (int i = 0; i < children.getLength(); i++) {
                    Node node = children.item(i);
                    if ("version".equals(node.getNodeName())) {
                        node.setTextContent(version);
                        break;
                    }
                }
                writePom(doc);
                System.out.println("패키지가 업데이트되었습니다: " + groupId + ":" + artifactId + ":" + version);
            } else {
                System.out.println("업데이트할 패키지를 찾을 수 없습니다.");
            }
        } catch (Exception e) {
            System.err.println("pom.xml 처리 오류: " + e.getMessage());
        }
    }

    public void removeDependency(String groupId, String artifactId) {
        try {
            Document doc = loadPom();
            Element dependency = findDependency(doc, groupId, artifactId);

            if (dependency != null) {
                dependency.getParentNode().removeChild(dependency);
                writePom(doc);
                System.out.println("패키지가 삭제되었습니다: " + groupId + ":" + artifactId);
            } else {
                System.out.println("삭제할 패키지를 찾을 수 없습니다.");
            }
        } catch (Exception e) {
            System.err.println("pom.xml 처리 오류: " + e.getMessage());
        }
    }

    public void listDependencies() {
        try {
            Document doc = loadPom();
            NodeList list = doc.getElementsByTagName("dependency");
            System.out.println("=== 현재 설정된 패키지 목록 ===");
            for (int i = 0; i < list.getLength(); i++) {
                Element dep = (Element) list.item(i);
                String g = dep.getElementsByTagName("groupId").item(0).getTextContent();
                String a = dep.getElementsByTagName("artifactId").item(0).getTextContent();
                String v = dep.getElementsByTagName("version").item(0).getTextContent();
                System.out.println(" - " + g + ":" + a + ":" + v);
            }
        } catch (Exception e) {
            System.err.println("pom.xml 읽기 오류: " + e.getMessage());
        }
    }

    public void refreshDependencies() {
        try {
            ProcessBuilder builder = new ProcessBuilder("mvn", "clean", "install");
            builder.inheritIO(); // 출력 보기
            Process process = builder.start();
            int exitCode = process.waitFor();

            if (exitCode == 0) {
                System.out.println("의존성 로드 완료");
            } else {
                System.err.println("의존성 로드 실패 (코드 " + exitCode + ")");
            }
        } catch (Exception e) {
            System.err.println("의존성 로드 실행 오류: " + e.getMessage());
        }
    }

    // === 내부 유틸 ===

    private Document loadPom() throws Exception {
        File file = new File(POM_FILE);
        if (!file.exists()) {
            throw new FileNotFoundException("pom.xml 파일이 존재하지 않습니다.");
        }

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();
        return builder.parse(file);
    }

    private void writePom(Document doc) throws Exception {
        Transformer transformer = TransformerFactory.newInstance().newTransformer();
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");
        DOMSource source = new DOMSource(doc);
        StreamResult result = new StreamResult(new File(POM_FILE));
        transformer.transform(source, result);
    }

    private Node getOrCreateDependenciesNode(Document doc) {
        NodeList dependenciesList = doc.getElementsByTagName("dependencies");
        if (dependenciesList.getLength() > 0) {
            return dependenciesList.item(0);
        }

        // <dependencies>가 없는 경우 생성
        Element project = doc.getDocumentElement();
        Element dependencies = doc.createElement("dependencies");
        project.appendChild(dependencies);
        return dependencies;
    }

    private Element findDependency(Document doc, String groupId, String artifactId) {
        NodeList list = doc.getElementsByTagName("dependency");
        for (int i = 0; i < list.getLength(); i++) {
            Element dep = (Element) list.item(i);
            String g = getTagValue(dep, "groupId");
            String a = getTagValue(dep, "artifactId");
            if (groupId.equals(g) && artifactId.equals(a)) {
                return dep;
            }
        }
        return null;
    }

    private String getTagValue(Element element, String tagName) {
        NodeList tagList = element.getElementsByTagName(tagName);
        if (tagList.getLength() > 0) {
            return tagList.item(0).getTextContent();
        }
        return null;
    }
}
