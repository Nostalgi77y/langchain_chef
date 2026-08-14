package com.aichef.controller;
import com.aichef.conversation.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/conversations")
public class ConversationController {
 private final ConversationService service; public ConversationController(ConversationService s){service=s;}
 @PostMapping public ChefConversation create(){return service.create();}
 @GetMapping public List<ChefConversation> list(){return service.list();}
 @GetMapping("/{id}/turns") public List<ChefTurn> turns(@PathVariable String id){return service.getTurns(id);}
 @DeleteMapping("/{id}/memory") public void clear(@PathVariable String id){service.clear(id);}
 @DeleteMapping("/{id}") public void delete(@PathVariable String id){service.delete(id);}
}
