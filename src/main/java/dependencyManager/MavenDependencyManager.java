//package dependencyManager;
//
//import java.io.*;
//import java.nio.file.*;
//import java.util.*;
//import java.util.regex.*;
//
//public class MavenDependencyManager implements DependencyManagementApi {
//    private static final String MAVEN_FILE = "pom.xml";
//
//    @Override
//    public String addDependency(String pkg, String version) {
//        try {
//            List<String> lines = Files.readAllLines(Paths.get(MAVEN_FILE));
//            boolean alreadyExists = false;
//
//            List<String> newLines = new ArrayList<>();
//            for (String line : lines) {
//                if (line.contains(pkg)) {
//                    alreadyExists = true;
//                    break;
//                }
//
//                newLines.add(line);
//                if (line.trim().equals("<dependencies>")) {
//                    newLines.add("    <dependency>");
//                    newLines.add("        <groupId>" + pkg.split(":")[0] + "</groupId>");
//                    newLines.add("        <artifactId>" + pkg.split(":")[1] + "</artifactId>");
//                    newLines.add("        <version>" + version + "</version>");
//                    newLines.add("    </dependency>");
//                }
//            }
//
//            if (!alreadyExists) {
//                Files.write(Paths.get(MAVEN_FILE), newLines);
//                System.out.println("패키지가 추가되었습니다: " + pkg + ":" + version);
//            } else {
//                System.out.println("이미 존재하는 패키지입니다.");
//            }
//
//        } catch (IOException e) {
//            System.err.println("pom.xml 처리 오류: " + e.getMessage());
//        }
//    }
//
//    @Override
//    public String updateDependency(String pkg, String version) {
//        try {
//            List<String> lines = Files.readAllLines(Paths.get(MAVEN_FILE));
//            Pattern pattern = Pattern.compile("<dependency>.*?<groupId>" + Pattern.quote(pkg.split(":")[0]) + "</groupId>.*?<artifactId>" + Pattern.quote(pkg.split(":")[1]) + "</artifactId>.*?</dependency>", Pattern.DOTALL);
//
//            List<String> newLines = new ArrayList<>();
//            boolean found = false;
//
//            for (String line : lines) {
//                Matcher matcher = pattern.matcher(line);
//                if (matcher.find()) {
//                    String newLine = line.replaceAll("(<version>).*?(</version>)", "$1" + version + "$2");
//                    newLines.add(newLine);
//                    found = true;
//                } else {
//                    newLines.add(line);
//                }
//            }
//
//            if (found) {
//                Files.write(Paths.get(MAVEN_FILE), newLines);
//                System.out.println("패키지가 업데이트되었습니다: " + pkg + ":" + version);
//            } else {
//                System.out.println("업데이트할 패키지를 찾을 수 없습니다.");
//            }
//
//        } catch (IOException e) {
//            System.err.println("pom.xml 처리 오류: " + e.getMessage());
//        }
//    }
//
//    @Override
//    public String removeDependency(String pkg) {
//        try {
//            List<String> lines = Files.readAllLines(Paths.get(MAVEN_FILE));
//            Pattern pattern = Pattern.compile("<dependency>.*?<groupId>" + Pattern.quote(pkg.split(":")[0]) + "</groupId>.*?<artifactId>" + Pattern.quote(pkg.split(":")[1]) + "</artifactId>.*?</dependency>", Pattern.DOTALL);
//
//            List<String> newLines = new ArrayList<>();
//            boolean removed = false;
//
//            for (String line : lines) {
//                if (pattern.matcher(line).find()) {
//                    removed = true;
//                } else {
//                    newLines.add(line);
//                }
//            }
//
//            if (removed) {
//                Files.write(Paths.get(MAVEN_FILE), newLines);
//                System.out.println("패키지가 삭제되었습니다: " + pkg);
//            } else {
//                System.out.println("삭제할 패키지를 찾을 수 없습니다.");
//            }
//
//        } catch (IOException e) {
//            System.err.println("pom.xml 처리 오류: " + e.getMessage());
//        }
//    }
//
//    @Override
//    public String listDependencies() {
//        try {
//            List<String> lines = Files.readAllLines(Paths.get(MAVEN_FILE));
//            System.out.println("=== 현재 설정된 패키지 목록 ===");
//            for (String line : lines) {
//                if (line.trim().startsWith("<dependency>")) {
//                    String groupId = "";
//                    String artifactId = "";
//                    String version = "";
//                    while (!(line = lines.iterator().next()).trim().equals("</dependency>")) {
//                        if (line.trim().startsWith("<groupId>")) {
//                            groupId = line.trim().replace("<groupId>", "").replace("</groupId>", "");
//                        }
//                        if (line.trim().startsWith("<artifactId>")) {
//                            artifactId = line.trim().replace("<artifactId>", "").replace("</artifactId>", "");
//                        }
//                        if (line.trim().startsWith("<version>")) {
//                            version = line.trim().replace("<version>", "").replace("</version>", "");
//                        }
//                    }
//                    System.out.println(" - " + groupId + ":" + artifactId + ":" + version);
//                }
//            }
//        } catch (IOException e) {
//            System.err.println("pom.xml 읽기 오류: " + e.getMessage());
//        }
//    }
//
//    @Override
//    public String refreshDependencies() {
//        try {
//            String os = System.getProperty("os.name").toLowerCase();
//            boolean isWindows = os.contains("win");
//
//            String mavenCommand = isWindows ? "mvn.cmd" : "mvn";
//            File mavenFile = new File(mavenCommand);
//
//            if (!mavenFile.exists()) {
//                System.out.println("Maven wrapper 파일이 없어 시스템 Maven으로 대체합니다.");
//                mavenCommand = "mvn";
//            }
//
//            ProcessBuilder builder = new ProcessBuilder(mavenCommand, "clean", "install");
//
//            // 콘솔 출력 보기 원할 경우 inheritIO 사용
//            builder.inheritIO(); // 디버깅을 위해 출력 보이게 설정
//
//            Process process = builder.start();
//            int exitCode = process.waitFor();
//
//            if (exitCode == 0) {
//                System.out.println("의존성 로드 완료");
//            } else {
//                System.err.println("의존성 로드 실패 (코드 " + exitCode + ")");
//            }
//        } catch (Exception e) {
//            System.err.println("의존성 로드 실행 오류: " + e.getMessage());
//        }
//    }
//}
