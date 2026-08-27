package com.aichef.conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface TurnRepository extends JpaRepository<ChefTurn,Long>{
    List<ChefTurn> findByUserIdAndConversationIdOrderByCreatedAtAsc(String userId,String conversationId);
    List<ChefTurn> findTop6ByUserIdAndConversationIdOrderByCreatedAtDesc(String userId,String conversationId);
    void deleteByUserIdAndConversationId(String userId,String conversationId);
}
