package jpm;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.regex.*;

public class MavenResolver {
    public String getLatestVersion(String coordinate) {
        try {
            String[] parts = coordinate.split(":");
            if (parts.length != 2) return null;

            String group = parts[0];
            String artifact = parts[1];

            // 쿼리 전체를 먼저 조립한 후, 인코딩
            String queryRaw = String.format("g:\"%s\" AND a:\"%s\"", group, artifact);
            String queryEncoded = URLEncoder.encode(queryRaw, StandardCharsets.UTF_8);

            String url = "https://search.maven.org/solrsearch/select?q=" + queryEncoded + "&rows=1&wt=json";

            HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/json");

            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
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
