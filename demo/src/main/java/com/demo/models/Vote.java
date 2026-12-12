package com.demo.models;

import com.framework.annotations.data.Id;
import com.framework.annotations.data.Table;
import com.framework.data.Model;

/**
 * One vote per user per post: value is +1 (like) or -1 (dislike).
 * The vote buttons toggle: same vote again removes it, the other switches it.
 */
@Table("votes")
public class Vote extends Model<Vote> {

    @Id
    private int id;

    private int userId;
    private int postId;
    private int value; // +1 like, -1 dislike

    public Vote() {}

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

    public int getValue() {
        return value;
    }

    public void setValue(int value) {
        this.value = value;
    }
}
