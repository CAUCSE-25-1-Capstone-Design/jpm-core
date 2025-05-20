package repository;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.regex.*;

public class MavenCentralSearcher {
    public String[] getLatestVersions(String[] coordinates) { ////////////////////
        System.out.println("탐색 시작");
        String[] latestVersions = new String[coordinates.length]; ////////////////////
        for (int i = 0; i < coordinates.length; i++) { ////////////////////
            try {
                String coordinate = coordinates[i]; ////////////////////
                String[] parts = coordinate.split(":");
                if (parts.length != 2) {
                    latestVersions[i] = null; ////////////////////
                    continue;
                }

                String group = parts[0];
                String artifact = parts[1];

                System.out.println("쿼리 생성");
                // 전체 쿼리 문자열을 먼저 만들고 인코딩
                String queryRaw = String.format("g:\"%s\" AND a:\"%s\"", group, artifact);
                String encodedQuery = URLEncoder.encode(queryRaw, StandardCharsets.UTF_8.toString());

                // URL에 인코딩된 쿼리 붙이기
                String url = "https://search.maven.org/solrsearch/select?q=" + encodedQuery + "&rows=1&wt=json";

                System.out.println("HTTP 보내기");
                HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("Accept", "application/json");

                if (conn.getResponseCode() != 200) {
                    throw new IOException("HTTP error code: " + conn.getResponseCode());
                }

                System.out.println("읽어오기");
                BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder json = new StringBuilder();
                String line;
                while ((line = in.readLine()) != null) {
                    json.append(line);
                }
                in.close();

                Pattern p = Pattern.compile("\"latestVersion\"\\s*:\\s*\"(.*?)\"");
                Matcher m = p.matcher(json.toString());
                if (m.find()) {
                    latestVersions[i] = m.group(1); ////////////////////
                } else {
                    latestVersions[i] = null; ////////////////////
                }

                System.out.println("탐색 끝");
                
            } catch (Exception e) {
                System.err.println("Maven 버전 조회 실패 (" + coordinates[i] + "): " + e.getMessage()); ////////////////////latestVersions[i] = null; ////////////////////
            }
        }
        return latestVersions; ////////////////////
    }

    public String getLatestVersion(String coordinate) {
        try {
            String[] parts = coordinate.split(":");
            if (parts.length != 2) return null;

            String group = parts[0];
            String artifact = parts[1];

            // 전체 쿼리 문자열을 먼저 만들고 인코딩
            String queryRaw = String.format("g:\"%s\" AND a:\"%s\"", group, artifact);
            String encodedQuery = URLEncoder.encode(queryRaw, StandardCharsets.UTF_8.toString());

            // URL에 인코딩된 쿼리 붙이기
            String url = "https://search.maven.org/solrsearch/select?q=" + encodedQuery + "&rows=1&wt=json";

            HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/json");

            if (conn.getResponseCode() != 200) {
                throw new IOException("HTTP error code: " + conn.getResponseCode());
            }

            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder json = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) {
                json.append(line);
            }
            in.close();

            Pattern p = Pattern.compile("\"latestVersion\"\\s*:\\s*\"(.*?)\"");
            Matcher m = p.matcher(json.toString());
            if (m.find()) {
                return m.group(1);
            }

        } catch (Exception e) {
            System.err.println("Maven 버전 조회 실패: " + e.getMessage());
        }
        return null;
    }
}
