package com.shavabook.models;

import com.framework.annotations.data.Id;
import com.framework.annotations.data.Required;
import com.framework.annotations.data.Table;
import com.framework.data.Model;

@Table("comments")
public class Comment extends Model<Comment> {

    @Id
    private int id;

    private int userId;
    private int postId;

    @Required
    private String body;

    private String createdAt;

    public Comment() {}

    public int getId() {
        return id;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public int getPostId() {
        return postId;
    }

    public void setPostId(int postId) {
        this.postId = postId;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
