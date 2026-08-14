package com.aichef.conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ConversationRepository extends JpaRepository<ChefConversation,String>{List<ChefConversation> findAllByOrderByUpdatedAtDesc();}

