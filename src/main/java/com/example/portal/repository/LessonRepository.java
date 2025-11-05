package com.example.portal.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import com.example.portal.OnlineLearningPortalApplication.Lesson;

public interface LessonRepository extends JpaRepository<Lesson, Long> {
    List<Lesson> findByCourseIdOrderByPositionIndexAsc(Long courseId);
    Long countByCourseId(Long courseId);
}
