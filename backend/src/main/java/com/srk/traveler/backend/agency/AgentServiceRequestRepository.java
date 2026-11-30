package com.srk.traveler.backend.agency;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentServiceRequestRepository extends JpaRepository<AgentServiceRequest, Long> {
    List<AgentServiceRequest> findAllByOrderByCreatedAtDesc();

    List<AgentServiceRequest> findAllByAgent_IdOrderByCreatedAtDesc(Long agentId);

    boolean existsByAgent_IdAndStatus(Long agentId, AgentServiceRequestStatus status);

    void deleteAllByAgent_Id(Long agentId);
}
