package com.aichef.conversation;

import com.aichef.model.ChefResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class ConversationService {
    private final ConversationRepository conversations; private final TurnRepository turns; private final ObjectMapper mapper;
    public ConversationService(ConversationRepository c,TurnRepository t,ObjectMapper m){conversations=c;turns=t;mapper=m;}
    public ChefConversation create(String userId){return conversations.save(new ChefConversation(UUID.randomUUID().toString(),userId,"新会话"));}
    public ChefConversation ensure(String userId,String id){
        return conversations.findByIdAndUserId(id,userId).orElseGet(()->{
            if(conversations.existsById(id))throw new IllegalArgumentException("会话不存在或无权访问");
            return conversations.save(new ChefConversation(id,userId,"新会话"));
        });
    }
    public List<ChefConversation> list(String userId){return conversations.findByUserIdOrderByUpdatedAtDesc(userId);}
    public List<ChefTurn> getTurns(String userId,String id){requireConversation(userId,id);return turns.findByUserIdAndConversationIdOrderByCreatedAtAsc(userId,id);}
    public String recentMemory(String userId,String id){
        if(id==null||id.isBlank())return "无";requireConversation(userId,id);var list=new ArrayList<>(turns.findTop6ByUserIdAndConversationIdOrderByCreatedAtDesc(userId,id));Collections.reverse(list);
        StringBuilder out=new StringBuilder();for(ChefTurn t:list){out.append("用户：").append(t.getUserText()).append("\n私厨已回复：");try{ChefResponse r=mapper.readValue(t.getResponseJson(),ChefResponse.class);out.append(r.recipes().stream().map(ChefResponse.Recipe::name).toList());}catch(Exception ignored){out.append("已生成菜单");}out.append('\n');}return out.toString();
    }
    public void saveTurn(String userId,String id,String userText,ChefResponse response)throws Exception{ChefConversation c=ensure(userId,id);if("新会话".equals(c.getTitle()))c.setTitle(userText==null||userText.isBlank()?"图片食材分析":userText.substring(0,Math.min(18,userText.length())));c.touch();conversations.save(c);turns.save(new ChefTurn(userId,id,userText==null?"上传了一张食材图片":userText,mapper.writeValueAsString(response)));}
    @Transactional public void clear(String userId,String id){requireConversation(userId,id);turns.deleteByUserIdAndConversationId(userId,id);}
    @Transactional public void delete(String userId,String id){ChefConversation c=requireConversation(userId,id);turns.deleteByUserIdAndConversationId(userId,id);conversations.delete(c);}
    private ChefConversation requireConversation(String userId,String id){return conversations.findByIdAndUserId(id,userId).orElseThrow(()->new IllegalArgumentException("会话不存在或无权访问"));}
}
