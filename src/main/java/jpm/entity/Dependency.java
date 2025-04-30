package jpm.entity;

import lombok.*;

/**
 * 프로젝트 의존성을 나타내는 내부 클래스
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class Dependency {
    private String groupId;        // 그룹 ID
    private String artifactId;     // 아티팩트 ID
    private String version;        // 버전
    private String scope;          // 스코프 (Maven: compile, test, provided / Gradle: compileOnly, implementation, testImplementation, runtileOnly,  ... 등)
    private boolean optional;      // 선택적 여부
}