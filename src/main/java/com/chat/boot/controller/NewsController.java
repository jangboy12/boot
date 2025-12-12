package com.chat.boot.controller;

import com.chat.boot.service.GeminiService;
import com.chat.boot.service.NewsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
@RestController
@RequestMapping("/news")
@RequiredArgsConstructor
public class NewsController {

    private final NewsService newsService;
    private final GeminiService geminiService;

    // 1) 키워드 검색 (q 없으면 "뉴스"로 처리됨 – 서비스에서 기본값 처리)
    @GetMapping
    public ResponseEntity<?> getNews(@RequestParam(required = false) String q) {
        return ResponseEntity.ok(newsService.getNews(q));
    }

    @GetMapping("/themes")
    public ResponseEntity<?> themes(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category
    ) {

        // ✅ 실제로 네이버에 넘길 검색어 결정
        String keyword;
        if (q != null && !q.isBlank()) {
            keyword = q;                        // /themes?q=삼성전자
        } else if (category != null && !category.isBlank()) {
            keyword = category;                 // /themes?category=스포츠  → "스포츠"로 검색
        } else {
            keyword = "뉴스";                    // 둘 다 없으면 그냥 "뉴스"
        }

        // 1. 뉴스 가져오기
        Object newsResult = newsService.getNews(keyword);

        // 2. items 꺼내기
        Map<String, Object> root = (Map<String, Object>) newsResult;
        var items = (List<Map<String, Object>>) root.get("items");

        // 3. 테마별 그룹핑
        Map<String, List<Map<String, Object>>> grouped = new java.util.LinkedHashMap<>();

        if (items != null) {
            for (Map<String, Object> item : items) {
                String title = String.valueOf(item.get("title")).replaceAll("<.*?>", "");
                String desc  = String.valueOf(item.get("description")).replaceAll("<.*?>", "");

                String theme = classifyTheme(title, desc);

                grouped.computeIfAbsent(theme, k -> new java.util.ArrayList<>())
                        .add(item);
            }
        }

        // 4. category가 들어왔으면, 그 테마만 필터해서 리턴
        if (category != null && !category.isBlank()) {
            List<Map<String, Object>> filtered =
                    grouped.getOrDefault(category, List.of());

            return ResponseEntity.ok(
                    Map.of(
                            "keyword", keyword,
                            "category", category,
                            "count", filtered.size(),
                            "items", filtered
                    )
            );
        }

        // 5. category 없으면: 전체 테마별 묶음 리턴
        return ResponseEntity.ok(
                Map.of(
                        "keyword", keyword,
                        "grouped", grouped
                )
        );
    }



    /** 🔹 아주 단순한 테마 분류 로직 */
    private String classifyTheme(String title, String desc) {
        String text = (title + " " + desc).toLowerCase();

        // 예시: IT / 반도체 / 핸드폰
        if (text.contains("삼성전자") || text.contains("sk하이닉스") ||
                text.contains("애플") || text.contains("갤럭시") ||
                text.contains("ai") || text.contains("반도체") ||
                text.contains("it") || text.contains("스마트폰")||
                text.contains("과학")) {
            return "IT/과학";
        }

        if (text.contains("연예") || text.contains("결혼") ||
                text.contains("모델") || text.contains("개그")||
                text.contains("엔터")) {
            return "엔터";
        }

        // 예시: 증시 / 환율 / 기업 실적
        if (text.contains("증시") || text.contains("코스피") ||
                text.contains("코스닥") || text.contains("환율") ||
                text.contains("매출") || text.contains("실적") ||
                text.contains("투자") || text.contains("주가") ||
                text.contains("경제")) {
            return "경제";
        }

        // 예시: 정치
        if (text.contains("대통령") || text.contains("총리") ||
                text.contains("국회") || text.contains("의원") ||
                text.contains("선거") || text.contains("정치")) {
            return "정치";
        }

        // 예시: 스포츠
        if (text.contains("프로야구") || text.contains("kbo") ||
                text.contains("축구") || text.contains("k리그") ||
                text.contains("농구") || text.contains("배구") ||
                text.contains("골프") || text.contains("스포츠")) {
            return "스포츠";
        }

        // 예시: 사회
        if (text.contains("경찰") || text.contains("검찰") ||
                text.contains("사고") || text.contains("사망") ||
                text.contains("폭행") || text.contains("재판") ||
                text.contains("사회")) {
            return "사회";
        }

        // 그 외는 그냥 기타
        return "기타";
    }

    // 2) 전체 뉴스 리스트 느낌 (최신 뉴스)
    @GetMapping("/list")
    public ResponseEntity<?> list(@RequestParam(required = false) String q) {
        return ResponseEntity.ok(newsService.getNews(q));
    }

    // 3) 뉴스 검색 + 요약 + 사실 검증 한 번에
    @GetMapping("/analyze")
    public ResponseEntity<?> analyze(@RequestParam String q) {

        // 🔥 프론트에서 받은 기사 본문 그대로 사용
        String summary = geminiService.summarize(q);
        String verification = geminiService.verify(q);

        return ResponseEntity.ok(
                Map.of(
                        "summary", summary,
                        "verification", verification
                )
        );
    }


    @SuppressWarnings("unchecked")
    private String extractFirstNews(Object news) {
        Map<String, Object> map = (Map<String, Object>) news;
        var items = (List<Map<String, Object>>) map.get("items");

        if (items == null || items.isEmpty()) {
            return "뉴스 본문 없음";
        }

        var first = items.get(0);

        String title = first.get("title").toString().replaceAll("<.*?>", "");
        String desc  = first.get("description").toString().replaceAll("<.*?>", "");

        return title + "\n" + desc;
    }
}
