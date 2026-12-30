package com.eventhub.user.repo;

import com.eventhub.user.entity.User;
import com.eventhub.user.entity.UserRole;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            SELECT u FROM User u
            WHERE (:role IS NULL OR u.role = :role)
              AND (:isActive IS NULL OR u.isActive = :isActive)
              AND (:pattern IS NULL
                   OR LOWER(u.fullName) LIKE :pattern ESCAPE '!'
                   OR LOWER(u.email) LIKE :pattern ESCAPE '!'
                   OR u.phone LIKE :pattern ESCAPE '!')
            """)
    Page<User> search(@Param("role") UserRole role,
                      @Param("isActive") Boolean isActive,
                      @Param("pattern") String pattern,
                      Pageable pageable);

    long countByIsActiveTrue();
}
