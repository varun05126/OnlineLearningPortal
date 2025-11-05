package com.example.portal.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import com.example.portal.OnlineLearningPortalApplication.Course;

public interface CourseRepository extends JpaRepository<Course, Long> {
    List<Course> findByPublishedTrue();
}
