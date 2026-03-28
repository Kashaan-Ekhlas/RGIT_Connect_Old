package com.rgitconnect.doubt;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DoubtRepository extends JpaRepository<Doubt, Integer> {
    @EntityGraph(attributePaths = {"user", "respondedBy", "closedBy", "replies", "replies.user"})
    List<Doubt> findAllByOrderByCreatedAtDesc();
}
