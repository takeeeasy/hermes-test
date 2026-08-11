package com.example.macroai.notification_calendar.web;

import com.example.macroai.common.api.ApiResponse;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/calendar")
public class NotificationCalendarController {

    @GetMapping("/events")
    public ApiResponse<List<Map<String, Object>>> getEvents(
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) String importance) {
        // TODO: 경제 이벤트 캘린더 서비스 연동 필요
        return ApiResponse.success(Collections.emptyList());
    }
}
