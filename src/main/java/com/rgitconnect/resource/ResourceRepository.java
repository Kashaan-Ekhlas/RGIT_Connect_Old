package com.rgitconnect.resource;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ResourceRepository extends JpaRepository<ResourceEntity, Integer> {

    @Query("select r from ResourceEntity r where r.approved = true and (:topic is null or lower(r.topic) like lower(concat('%', :topic, '%'))) and (:semester is null or r.semester = :semester) and (:subject is null or r.subject = :subject)")
    List<ResourceEntity> searchApproved(@Param("topic") String topic,
                                        @Param("semester") String semester,
                                        @Param("subject") String subject);
    
    List<ResourceEntity> findByApprovedFalse();
}