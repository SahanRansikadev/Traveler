package com.srk.traveler.backend.agency;

import com.srk.traveler.backend.user.User;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "agent_service_requests")
public class AgentServiceRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agent_user_id", nullable = false)
    private User agent;

    @Column(nullable = false, length = 120)
    private String companyName;

    @Column(nullable = false, length = 120)
    private String registrationName;

    @Column(nullable = false, length = 25)
    private String phone;

    @Column(nullable = false, length = 160)
    private String location;

    @Column(nullable = false, length = 2000, columnDefinition = "text")
    private String description;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "agent_service_request_types", joinColumns = @JoinColumn(name = "request_id"))
    @OrderColumn(name = "service_type_order")
    @Column(name = "service_type", nullable = false, length = 20)
    private List<String> serviceTypes = new ArrayList<>();

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private AgentServiceRequestStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    protected AgentServiceRequest() {
    }

    public AgentServiceRequest(
            User agent,
            String companyName,
            String registrationName,
            String phone,
            String location,
            String description,
            List<String> serviceTypes
    ) {
        this.agent = agent;
        this.companyName = companyName;
        this.registrationName = registrationName;
        this.phone = phone;
        this.location = location;
        this.description = description;
        this.serviceTypes = new ArrayList<>(serviceTypes);
        this.status = AgentServiceRequestStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public User getAgent() {
        return agent;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getRegistrationName() {
        return registrationName;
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

    public List<String> getServiceTypes() {
        return List.copyOf(serviceTypes);
    }

    public AgentServiceRequestStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void approve() {
        status = AgentServiceRequestStatus.APPROVED;
    }

    public void cancel() {
        status = AgentServiceRequestStatus.CANCELLED;
    }
}
