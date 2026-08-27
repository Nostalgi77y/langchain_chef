package com.aichef.controller;

import com.aichef.model.ChefResponse;
import com.aichef.service.ChefAgentService;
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
                                @RequestHeader(value="X-Cloud-User-Id",defaultValue="local-user") String userId,
                                @RequestParam(required=false) @Size(max=2000) String ingredients,
                                @RequestParam(required=false) @Size(max=1000) String preferences,
                                @RequestPart(required=false) MultipartFile image) throws Exception {
        if (image != null && !image.isEmpty() && (image.getContentType() == null || !image.getContentType().startsWith("image/"))) throw new IllegalArgumentException("仅支持图片文件");
        if (image != null && image.getSize() > 5 * 1024 * 1024L) throw new IllegalArgumentException("图片处理后仍超过 5 MB，请换一张更小的图片");
        return service.analyze(userId, conversationId, ingredients, preferences, image);
    }
}
