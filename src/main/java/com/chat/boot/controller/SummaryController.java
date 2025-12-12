package com.chat.boot.controller;

import com.chat.boot.dto.SummaryRequest;
import com.chat.boot.service.GeminiService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/summary")
@RequiredArgsConstructor
public class SummaryController {

    private final GeminiService geminiService;

    @PostMapping
    public ResponseEntity<?> summarize(@RequestBody SummaryRequest req) {
        return ResponseEntity.ok(geminiService.summarize(req.getText()));
    }
}
