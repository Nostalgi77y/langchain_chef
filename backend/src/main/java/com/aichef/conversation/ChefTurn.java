package com.aichef.conversation;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(indexes = @Index(name = "idx_chef_turn_user_conversation_created", columnList = "user_id,conversation_id,created_at"))
public class ChefTurn {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", length = 64) private String userId;
    @Column(name = "conversation_id", length = 64) private String conversationId;
    @Column(length=2000) private String userText;
    @Lob @Column(columnDefinition="CLOB") private String responseJson;
    @Column(name = "created_at") private LocalDateTime createdAt;
    protected ChefTurn() {}
    public ChefTurn(String userId,String conversationId,String userText,String responseJson){this.userId=userId;this.conversationId=conversationId;this.userText=userText;this.responseJson=responseJson;this.createdAt=LocalDateTime.now();}
    public Long getId(){return id;} public String getConversationId(){return conversationId;} public String getUserText(){return userText;}
    public String getUserId(){return userId;}
    public String getResponseJson(){return responseJson;} public LocalDateTime getCreatedAt(){return createdAt;}
}
