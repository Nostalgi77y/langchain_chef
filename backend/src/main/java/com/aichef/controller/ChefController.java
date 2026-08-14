package com.aichef.controller;

import com.aichef.model.ChefResponse;
import com.aichef.service.ChefAgentService;
import com.aichef.service.ChefAgentService.AiUpstreamException;
import jakarta.validation.constraints.Size;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ChefController {
    private final ChefAgentService service;
    public ChefController(ChefAgentService service) { this.service = service; }
    @GetMapping("/health") public Map<String,String> health() { return Map.of("status", "ok"); }
    @PostMapping(value="/chef/analyze", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public ChefResponse analyze(@RequestParam(required=false) String conversationId,
                                @RequestParam(required=false) @Size(max=2000) String ingredients,
                                @RequestParam(required=false) @Size(max=1000) String preferences,
                                @RequestPart(required=false) MultipartFile image) throws Exception {
        if (image != null && !image.isEmpty() && (image.getContentType() == null || !image.getContentType().startsWith("image/"))) throw new IllegalArgumentException("仅支持图片文件");
        if (image != null && image.getSize() > 5 * 1024 * 1024L) throw new IllegalArgumentException("图片处理后仍超过 5 MB，请换一张更小的图片");
        return service.analyze(conversationId, ingredients, preferences, image);
    }
    @ExceptionHandler(Exception.class)
    ResponseEntity<Map<String,String>> error(Exception e) {
        HttpStatus status = e instanceof IllegalArgumentException ? HttpStatus.BAD_REQUEST
                : e instanceof AiUpstreamException ? HttpStatus.SERVICE_UNAVAILABLE
                : HttpStatus.INTERNAL_SERVER_ERROR;
        String message = e.getMessage();
        if (message == null || message.isBlank()) message = "服务暂时不可用，请稍后重试";
        return ResponseEntity.status(status).body(Map.of("message", message));
    }
}
