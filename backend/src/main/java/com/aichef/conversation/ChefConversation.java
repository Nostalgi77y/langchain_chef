package com.aichef.conversation;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(indexes = @Index(name = "idx_chef_conversation_user_updated", columnList = "user_id,updated_at"))
public class ChefConversation {
    @Id private String id;
    @Column(name = "user_id", length = 64) private String userId;
    private String title;
    @Column(name = "created_at") private LocalDateTime createdAt;
    @Column(name = "updated_at") private LocalDateTime updatedAt;
    protected ChefConversation() {}
    public ChefConversation(String id, String userId, String title) { this.id=id; this.userId=userId; this.title=title; this.createdAt=LocalDateTime.now(); this.updatedAt=this.createdAt; }
    public String getId(){return id;} public String getTitle(){return title;} public void setTitle(String v){title=v;}
    public String getUserId(){return userId;}
    public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getUpdatedAt(){return updatedAt;} public void touch(){updatedAt=LocalDateTime.now();}
}
