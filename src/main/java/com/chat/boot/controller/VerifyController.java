package com.chat.boot.controller;

import com.chat.boot.dto.VerifyRequest;
import com.chat.boot.service.GeminiService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/verify")
@RequiredArgsConstructor
public class VerifyController {

    private final GeminiService geminiService;

    @PostMapping
    public ResponseEntity<?> verify(@RequestBody VerifyRequest req) {
        return ResponseEntity.ok(geminiService.verify(req.getText()));
    }
}
