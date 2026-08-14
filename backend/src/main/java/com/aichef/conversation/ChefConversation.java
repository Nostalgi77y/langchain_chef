package com.aichef.conversation;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class ChefConversation {
    @Id private String id;
    private String title;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    protected ChefConversation() {}
    public ChefConversation(String id, String title) { this.id=id; this.title=title; this.createdAt=LocalDateTime.now(); this.updatedAt=this.createdAt; }
    public String getId(){return id;} public String getTitle(){return title;} public void setTitle(String v){title=v;}
    public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getUpdatedAt(){return updatedAt;} public void touch(){updatedAt=LocalDateTime.now();}
}

