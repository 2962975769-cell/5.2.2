package com.hanzi.coach.controller;

import com.hanzi.coach.dto.WritingRequest;
import com.hanzi.coach.dto.WritingResponse;
import com.hanzi.coach.service.StrokeRecognitionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/recognition")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class RecognitionController {
    
    private final StrokeRecognitionService recognitionService;
    
    @PostMapping("/recognize")
    public ResponseEntity<WritingResponse> recognize(@Valid @RequestBody WritingRequest request) {
        log.info("收到识别请求: 汉字={}, 笔画数={}, 用户={}", 
                request.getCharacter(), 
                request.getStrokes().size(),
                request.getUserId());
        
        try {
            WritingResponse response = recognitionService.recognize(request);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("识别过程发生错误", e);
            return ResponseEntity.internalServerError()
                    .body(WritingResponse.builder()
                            .character(request.getCharacter())
                            .success(false)
                            .message("识别失败: " + e.getMessage())
                            .build());
        }
    }
    
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("OK");
    }
}
