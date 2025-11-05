package com.example.portal.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.example.portal.OnlineLearningPortalApplication.User;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String u);
    Optional<User> findByEmail(String e);
}
