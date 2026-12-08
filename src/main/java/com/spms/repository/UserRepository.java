package com.spms.repository;

import com.spms.model.Role;
import com.spms.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    /** Used by AttendantAlertObserver to notify every attendant. */
    List<User> findByRole(Role role);
}
