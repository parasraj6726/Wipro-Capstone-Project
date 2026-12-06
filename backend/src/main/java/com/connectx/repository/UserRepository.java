package com.connectx.repository;

import com.connectx.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    List<User> findByIdNotOrderByUsernameAsc(Long excludeUserId);

    @Query("""
        SELECT u FROM User u
        WHERE u.id <> :excludeUserId
          AND (LOWER(u.username) LIKE LOWER(CONCAT('%', :query, '%'))
               OR LOWER(u.email) LIKE LOWER(CONCAT('%', :query, '%')))
        ORDER BY u.username ASC
        """)
    List<User> searchUsers(@Param("query") String query, @Param("excludeUserId") Long excludeUserId);
}
