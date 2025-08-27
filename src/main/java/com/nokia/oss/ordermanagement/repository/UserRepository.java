package com.nokia.oss.ordermanagement.repository;

import com.nokia.oss.ordermanagement.entity.User;
import com.nokia.oss.ordermanagement.entity.User.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUserId(String userId);

    Optional<User> findByEmail(String email);

    List<User> findByRole(UserRole role);

    List<User> findByActiveTrue();

    boolean existsByUserId(String userId);

    boolean existsByEmail(String email);
}