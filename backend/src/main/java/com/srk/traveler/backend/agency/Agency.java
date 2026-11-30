package com.srk.traveler.backend.agency;

import com.srk.traveler.backend.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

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

    @Column(name = "registration_name", length = 120)
    private String registrationName;

    @Column(nullable = false, length = 2000, columnDefinition = "text")
    private String description;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "agency_service_types", joinColumns = @JoinColumn(name = "agency_id"))
    @OrderColumn(name = "service_type_order")
    @Column(name = "service_type", nullable = false, length = 20)
    private List<String> serviceTypes = new ArrayList<>();

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agent_user_id", unique = true)
    private User agent;

    protected Agency() {
    }

    public Agency(String name, String email, String phone, String location, String description, User agent) {
        this(name, email, phone, location, null, description, agent, List.of("hotel", "transport", "travel"));
    }

    public Agency(
            String name,
            String email,
            String phone,
            String location,
            String registrationName,
            String description,
            User agent,
            List<String> serviceTypes
    ) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.location = location;
        this.registrationName = registrationName;
        this.description = description;
        this.agent = agent;
        this.serviceTypes = new ArrayList<>(serviceTypes);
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

    public String getRegistrationName() {
        return registrationName;
    }

    public String getDescription() {
        return description;
    }

    public List<String> getServiceTypes() {
        return List.copyOf(serviceTypes);
    }

    public User getAgent() {
        return agent;
    }

    public void update(String name, String email, String phone, String location, String description, User agent) {
        update(name, email, phone, location, registrationName, description, agent, serviceTypes);
    }

    public void update(
            String name,
            String email,
            String phone,
            String location,
            String registrationName,
            String description,
            User agent,
            List<String> serviceTypes
    ) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.location = location;
        this.registrationName = registrationName;
        this.description = description;
        this.agent = agent;
        this.serviceTypes.clear();
        this.serviceTypes.addAll(serviceTypes);
    }

    public void unassignAgent() {
        this.agent = null;
    }
}
