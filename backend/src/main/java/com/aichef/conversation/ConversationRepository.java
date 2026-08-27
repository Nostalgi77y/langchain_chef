package com.aichef.conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface ConversationRepository extends JpaRepository<ChefConversation,String>{
    List<ChefConversation> findByUserIdOrderByUpdatedAtDesc(String userId);
    Optional<ChefConversation> findByIdAndUserId(String id,String userId);
}
