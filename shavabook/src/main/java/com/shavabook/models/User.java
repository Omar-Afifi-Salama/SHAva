package com.shavabook.models;

import com.framework.annotations.data.Id;
import com.framework.annotations.data.Required;
import com.framework.annotations.data.Table;
import com.framework.data.Model;

@Table("users")
public class User extends Model<User> {

    @Id
    private int id;

    @Required
    private String username;

    @Required
    private String password;

    public User() {}

    public User(String username, String password) {
        this.username = username;
        this.password = password;
    }

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
