package com.aichef.controller;
import com.aichef.conversation.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/conversations")
public class ConversationController {
 private final ConversationService service; public ConversationController(ConversationService s){service=s;}
 @PostMapping public ChefConversation create(@RequestHeader(value="X-Cloud-User-Id",defaultValue="local-user")String userId){return service.create(userId);}
 @GetMapping public List<ChefConversation> list(@RequestHeader(value="X-Cloud-User-Id",defaultValue="local-user")String userId){return service.list(userId);}
 @GetMapping("/{id}/turns") public List<ChefTurn> turns(@RequestHeader(value="X-Cloud-User-Id",defaultValue="local-user")String userId,@PathVariable String id){return service.getTurns(userId,id);}
 @DeleteMapping("/{id}/memory") public void clear(@RequestHeader(value="X-Cloud-User-Id",defaultValue="local-user")String userId,@PathVariable String id){service.clear(userId,id);}
 @DeleteMapping("/{id}") public void delete(@RequestHeader(value="X-Cloud-User-Id",defaultValue="local-user")String userId,@PathVariable String id){service.delete(userId,id);}
}
