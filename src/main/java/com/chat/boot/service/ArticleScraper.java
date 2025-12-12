package com.chat.boot.service;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;

@Service
public class ArticleScraper {

    public String extract(String url) {
        try {
            Document doc = Jsoup.connect(url).get();
            return doc.text();
        } catch (Exception e) {
            return null;
        }
    }
}
