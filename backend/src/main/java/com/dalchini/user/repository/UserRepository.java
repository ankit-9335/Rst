package com.dalchini.user.repository;

import com.dalchini.user.entity.Role;
import com.dalchini.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    Optional<User> findByPhone(String phone);
    boolean existsByEmail(String email);
    boolean existsByPhone(String phone);
    Optional<User> findByPasswordResetToken(String token);
    List<User> findByRole(Role role);
    long countByRole(Role role);
    long countByIsActiveTrue();

    @org.springframework.data.jpa.repository.Query("SELECT u FROM User u WHERE (:role IS NULL OR u.role = :role) AND " +
            "(:search IS NULL OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(u.lastName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "u.phone LIKE CONCAT('%', :search, '%')) ORDER BY u.createdAt DESC")
    org.springframework.data.domain.Page<User> searchUsers(
            @org.springframework.data.repository.query.Param("role") Role role,
            @org.springframework.data.repository.query.Param("search") String search,
            org.springframework.data.domain.Pageable pageable);
}
