package com.example.macroai.user_settings.web;

import com.example.macroai.common.api.ApiResponse;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/settings")
public class UserSettingsController {

    @GetMapping("")
    public ApiResponse<Map<String, Object>> getSettings() {
        // TODO: 사용자 설정 조회 서비스 연동 필요
        Map<String, Object> dummySettings = Map.of(
                "notificationEnabled", true,
                "defaultCurrency", "KRW",
                "theme", "light"
        );
        return ApiResponse.success(dummySettings);
    }

    @PutMapping("")
    public ApiResponse<Map<String, Object>> updateSettings(
            @RequestBody Map<String, Object> request) {
        // TODO: 사용자 설정 수정 서비스 연동 필요
        return ApiResponse.success(request);
    }
}
