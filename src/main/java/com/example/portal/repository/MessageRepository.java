package com.example.portal.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import com.example.portal.OnlineLearningPortalApplication.Message;

public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByCourseIdOrderByCreatedAtDesc(Long courseId);
}
