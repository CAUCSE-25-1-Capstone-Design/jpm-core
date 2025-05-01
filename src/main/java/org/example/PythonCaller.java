package org.example;

import java.io.*;

public class PythonCaller {

    public static String callPython(String inputText) {
        String result = "";

        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "python", "C:\\Users\\PC\\Desktop\\Java\\IntelliJ_ws\\jpm-core\\args_infer.py", inputText
            );
            pb.redirectErrorStream(true);
            Process process = pb.start();

            BufferedReader in = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = in.readLine()) != null) {
                result += line;
            }
            in.close();
            process.waitFor();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return result;
    }

    public static void main(String[] args) {
        String userInput = "please install org.gradle:gradle-tooling-api:8.4";
        // 이름이 긴 패키지는 아직 오류 발생.
        // INSTALL(org.gradle:gradle-tooling-api:8.4_INSTALL(org.gradle:gradle-tooling-api:8.4_INSTALL(gradle-tooling-api:8.4_INSTALL(grad
        String predictedCommand = callPython(userInput);
        System.out.println(predictedCommand);

        // → 이후 predictedCommand에 따라 분기 처리  
        // ex: if (predictedCommand.startsWith("INSTALL")) { … }
    }
}

/*
그럼 이제 그 NLP 만들어야 함. ㄴㄴ 그걸 처리하는 걸 만들어야함
그래서 jpm "자연어" 이렇게 넣으면 요걸 받아서 따움표면 NLP로 보내면 되지 않을까
 */
