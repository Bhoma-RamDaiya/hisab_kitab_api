package com.hisabkitab.backend.user.infrastructure;
import com.hisabkitab.backend.user.domain.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<UserEntity,Long > {
    Optional<UserEntity> findByEmail(String email);

    Optional<UserEntity> findByUsername(String username);
    Optional<UserEntity> findByPhoneNumber(String phoneNumber);
    boolean existsByUsername(String username);
    List<UserEntity> findByNameContainingIgnoreCaseOrUsernameContainingIgnoreCase(
            String name,
            String username
    );

    @Query("""
    SELECT u
    FROM UserEntity u
    WHERE u.id <> :currentUserId
      AND (
          LOWER(u.name) LIKE LOWER(CONCAT('%', :query, '%'))
          OR LOWER(u.username) LIKE LOWER(CONCAT('%', :query, '%'))
      )
""")
    List<UserEntity> searchUsers(
            @Param("currentUserId") Long currentUserId,
            @Param("query") String query
    );


}