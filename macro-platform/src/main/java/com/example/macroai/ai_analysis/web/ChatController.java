package com.example.macroai.ai_analysis.web;

import com.example.macroai.common.api.ApiResponse;
import com.example.macroai.common.api.PageMeta;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1/chat/sessions")
public class ChatController {

    @PostMapping("")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createSession(
            @RequestBody Map<String, Object> request) {
        // TODO: 채팅 세션 생성 서비스 연동 필요
        Map<String, Object> dummySession = Map.of(
                "id", UUID.randomUUID().toString(),
                "title", "new chat session"
        );
        return ResponseEntity.status(201).body(ApiResponse.success(dummySession));
    }

    @GetMapping("")
    public ApiResponse<List<Map<String, Object>>> listSessions(
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "20") Integer size) {
        // TODO: 채팅 세션 목록 조회 서비스 연동 필요
        return ApiResponse.success(Collections.emptyList(), new PageMeta(page, size, 0));
    }

    @GetMapping("/{id}/messages")
    public ApiResponse<List<Map<String, Object>>> listMessages(
            @PathVariable String id,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "20") Integer size) {
        // TODO: 메시지 이력 조회 서비스 연동 필요
        return ApiResponse.success(Collections.emptyList(), new PageMeta(page, size, 0));
    }

    @PostMapping(value = "/{id}/messages", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter sendMessage(
            @PathVariable String id,
            @RequestBody Map<String, Object> request) {
        // TODO: 실제 AI 연동 필요 (SSE 스트리밍 응답)
        SseEmitter emitter = new SseEmitter();
        try {
            emitter.send(SseEmitter.event().name("message").data(Map.of("reply", "dummy reply")));
            emitter.complete();
        } catch (IOException e) {
            emitter.completeWithError(e);
        }
        return emitter;
    }
}
