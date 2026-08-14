package com.aichef.conversation;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class ChefTurn {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    private String conversationId;
    @Column(length=2000) private String userText;
    @Lob @Column(columnDefinition="CLOB") private String responseJson;
    private LocalDateTime createdAt;
    protected ChefTurn() {}
    public ChefTurn(String conversationId,String userText,String responseJson){this.conversationId=conversationId;this.userText=userText;this.responseJson=responseJson;this.createdAt=LocalDateTime.now();}
    public Long getId(){return id;} public String getConversationId(){return conversationId;} public String getUserText(){return userText;}
    public String getResponseJson(){return responseJson;} public LocalDateTime getCreatedAt(){return createdAt;}
}

