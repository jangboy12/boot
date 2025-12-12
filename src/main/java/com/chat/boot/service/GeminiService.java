package com.chat.boot.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class GeminiService {

    @Value("${gemini.api-key}")
    private String apiKey;

    private WebClient webClient = WebClient.create();

    // ✨ 사용할 최신 모델명
    private static final String MODEL = "gemini-2.0-flash";

    // ✨ 최신 공식 API Endpoint
    private static final String GEMINI_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/" + MODEL + ":generateContent";

    public String summarize(String text) {

        String prompt = "다음 뉴스를 3~5줄로 요약해줘:\n\n" + text;

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(
                                Map.of("text", prompt)
                        ))
                )
        );

        return webClient.post()
                .uri(GEMINI_URL)
                .header("x-goog-api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(Map.class)
                .map(res -> {
                    var candidates = (List<Map<String, Object>>) res.get("candidates");
                    var content = (Map<String, Object>) candidates.get(0).get("content");
                    var parts = (List<Map<String, Object>>) content.get("parts");
                    return (String) parts.get(0).get("text");   // 실제 요약 텍스트
                })
                .block();
    }

    public String verify(String text) {

        String prompt = """
            다음 뉴스 내용의 사실 여부를 0~100 사이의 정수 점수로 평가해 줘.
            0은 완전 허위, 100은 완전 사실에 가까움을 의미해.

            반드시 아래 JSON 형식만 출력해.
            마크다운, ``` 기호, 설명 문장 등은 절대 쓰지 마.

            {
              "truthPercent": 0-100,
              "reason": "한국어로 간단한 설명"
            }

            뉴스:
            %s
            """.formatted(text);

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(
                                Map.of("text", prompt)
                        ))
                )
        );

        return webClient.post()
                .uri(GEMINI_URL)
                .header("x-goog-api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(Map.class)
                .map(res -> {
                    var candidates = (List<Map<String, Object>>) res.get("candidates");
                    var content = (Map<String, Object>) candidates.get(0).get("content");
                    var parts = (List<Map<String, Object>>) content.get("parts");
                    return (String) parts.get(0).get("text"); // ✅ JSON 문자열만
                })
                .block();
    }
}
