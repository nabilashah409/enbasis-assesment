package com.example.app.entity;

import java.io.Serializable;
import java.util.Objects;

public class UserStoreAccessId implements Serializable {

    private Long user;
    private Long store;

    public UserStoreAccessId() {}

    public UserStoreAccessId(Long user, Long store) {
        this.user = user;
        this.store = store;
    }

    public Long getUser() { return user; }
    public void setUser(Long user) { this.user = user; }
    public Long getStore() { return store; }
    public void setStore(Long store) { this.store = store; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UserStoreAccessId that = (UserStoreAccessId) o;
        return Objects.equals(user, that.user) && Objects.equals(store, that.store);
    }

    @Override
    public int hashCode() {
        return Objects.hash(user, store);
    }
}
