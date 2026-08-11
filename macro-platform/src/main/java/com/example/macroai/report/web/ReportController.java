package com.example.macroai.report.web;

import com.example.macroai.common.api.ApiResponse;
import com.example.macroai.common.api.PageMeta;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    @PostMapping("")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createReport(
            @RequestBody Map<String, Object> request) {
        // TODO: 리포트 생성 요청 서비스 연동 필요
        Map<String, Object> dummyReport = Map.of(
                "id", UUID.randomUUID().toString(),
                "status", "PROCESSING"
        );
        return ResponseEntity.status(202).body(ApiResponse.success(dummyReport));
    }

    @GetMapping("")
    public ApiResponse<List<Map<String, Object>>> listReports(
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "20") Integer size) {
        // TODO: 리포트 목록 조회 서비스 연동 필요
        return ApiResponse.success(Collections.emptyList(), new PageMeta(page, size, 0));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> getReport(@PathVariable String id) {
        // TODO: 리포트 상세 조회 서비스 연동 필요
        Map<String, Object> dummyReport = Map.of(
                "id", id,
                "status", "COMPLETED",
                "title", "dummy report"
        );
        return ApiResponse.success(dummyReport);
    }

    @GetMapping("/{id}/sections/{sectionName}")
    public ApiResponse<Map<String, Object>> getReportSection(
            @PathVariable String id,
            @PathVariable String sectionName) {
        // TODO: 리포트 섹션 조회 서비스 연동 필요
        Map<String, Object> dummySection = Map.of(
                "reportId", id,
                "section", sectionName,
                "content", "dummy section content"
        );
        return ApiResponse.success(dummySection);
    }
}
