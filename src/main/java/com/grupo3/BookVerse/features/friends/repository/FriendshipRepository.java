package com.grupo3.BookVerse.features.friends.repository;

import com.grupo3.BookVerse.features.friends.domain.FriendshipEntity;
import com.grupo3.BookVerse.features.users.domain.UserStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FriendshipRepository
        extends JpaRepository<FriendshipEntity, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT f
            FROM FriendshipEntity f
            WHERE f.userLow.id = :low
              AND f.userHigh.id = :high
            """)
    Optional<FriendshipEntity> findPairForUpdate(
            @Param("low") Long low,
            @Param("high") Long high
    );

    @Query("""
            SELECT f
            FROM FriendshipEntity f
            WHERE f.userLow.id = :low
              AND f.userHigh.id = :high
            """)
    Optional<FriendshipEntity> findPair(
            @Param("low") Long low,
            @Param("high") Long high
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT f
            FROM FriendshipEntity f
            WHERE f.idExternal = :id
            """)
    Optional<FriendshipEntity> findByExternalForUpdate(
            @Param("id") UUID id
    );

    @Query("""
            SELECT f
            FROM FriendshipEntity f
            WHERE f.status = :status
              AND (
                    f.userLow.id = :userId
                    OR f.userHigh.id = :userId
              )
            """)
    List<FriendshipEntity> findForUser(
            @Param("userId") Long userId,
            @Param("status") FriendshipEntity.Status status
    );

    @Query("""
            SELECT f
            FROM FriendshipEntity f
            WHERE f.status = :status
              AND (
                    (f.userLow.id = :userId
                        AND f.userHigh.status = :activeStatus)
                    OR
                    (f.userHigh.id = :userId
                        AND f.userLow.status = :activeStatus)
              )
            """)
    List<FriendshipEntity> findActiveFriendsForUser(
            @Param("userId") Long userId,
            @Param("status") FriendshipEntity.Status status,
            @Param("activeStatus") UserStatus activeStatus
    );
}
