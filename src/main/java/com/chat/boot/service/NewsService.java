package com.chat.boot.service;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

@Service
@RequiredArgsConstructor
public class NewsService {

    @Value("${naver.client-id}")
    private String CLIENT_ID;

    @Value("${naver.client-secret}")
    private String CLIENT_SECRET;

    private WebClient webClient;

    @PostConstruct
    public void init() {

        this.webClient = WebClient.builder()
                .baseUrl("https://openapi.naver.com")
                .defaultHeader("X-Naver-Client-Id", CLIENT_ID)
                .defaultHeader("X-Naver-Client-Secret", CLIENT_SECRET)
                .build();
    }

    public Object getNews(String keyword) {

        // ✅ 여기서 기본 검색어 강제 세팅
        //    - null, "" , "   " 전부 "뉴스"로 대체
        String q = (keyword == null || keyword.isBlank()) ? "뉴스" : keyword;

        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/v1/search/news.json")
                        .queryParam("query", q)
                        .queryParam("display", 20)
                        .queryParam("sort", "date")
                        .build())
                .retrieve()
                .bodyToMono(Object.class)
                .block();
    }
}
