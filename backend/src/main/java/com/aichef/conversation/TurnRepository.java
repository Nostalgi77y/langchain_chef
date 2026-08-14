package com.aichef.conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface TurnRepository extends JpaRepository<ChefTurn,Long>{
    List<ChefTurn> findByConversationIdOrderByCreatedAtAsc(String conversationId);
    List<ChefTurn> findTop6ByConversationIdOrderByCreatedAtDesc(String conversationId);
    void deleteByConversationId(String conversationId);
}

