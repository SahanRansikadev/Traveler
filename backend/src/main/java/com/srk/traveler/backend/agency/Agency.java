package com.srk.traveler.backend.agency;

import com.srk.traveler.backend.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "agencies")
public class Agency {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 25)
    private String phone;

    @Column(nullable = false, length = 160)
    private String location;

    @Column(nullable = false, length = 2000, columnDefinition = "text")
    private String description;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agent_user_id", unique = true)
    private User agent;

    protected Agency() {
    }

    public Agency(String name, String email, String phone, String location, String description, User agent) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.location = location;
        this.description = description;
        this.agent = agent;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getLocation() {
        return location;
    }

    public String getDescription() {
        return description;
    }

    public User getAgent() {
        return agent;
    }

    public void update(String name, String email, String phone, String location, String description, User agent) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.location = location;
        this.description = description;
        this.agent = agent;
    }

    public void unassignAgent() {
        this.agent = null;
    }
}
