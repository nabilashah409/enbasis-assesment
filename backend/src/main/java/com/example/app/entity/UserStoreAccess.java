package com.example.app.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "user_store_access")
@IdClass(UserStoreAccessId.class)
public class UserStoreAccess {

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @MapsId("user")
    private User user;

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false)
    @MapsId("store")
    private Store store;

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Store getStore() { return store; }
    public void setStore(Store store) { this.store = store; }
}
