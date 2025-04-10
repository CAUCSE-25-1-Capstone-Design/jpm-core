package jpm;

import java.io.*;
import java.net.*;
import java.util.regex.*;

public class MavenResolver {
    public String getLatestVersion(String coordinate) {
        try {
            String[] parts = coordinate.split(":");
            if (parts.length != 2) return null;

            String group = URLEncoder.encode(parts[0], "UTF-8");
            String artifact = URLEncoder.encode(parts[1], "UTF-8");

            String url = String.format("https://search.maven.org/solrsearch/select?q=g:\"%s\"+AND+a:\"%s\"&rows=1&wt=json", group, artifact);

            HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("GET");

            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder json = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) {
                json.append(line);
            }
            in.close();

            Pattern p = Pattern.compile("\"latestVersion\":\"(.*?)\"");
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
