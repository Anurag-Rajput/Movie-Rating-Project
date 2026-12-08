package com.javabrains.ratings.repository;

import com.javabrains.ratings.entity.RatingMutationLockEntity;
import com.javabrains.ratings.entity.RatingMutationLockId;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RatingMutationLockJpaRepository extends JpaRepository<RatingMutationLockEntity, RatingMutationLockId> {
    @Modifying
    @Query(value = "MERGE INTO rating_mutation_locks (user_id, movie_id) "
            + "KEY (user_id, movie_id) VALUES (:userId, :movieId)", nativeQuery = true)
    int ensureLock(@Param("userId") String userId, @Param("movieId") String movieId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select lockRow from RatingMutationLockEntity lockRow "
            + "where lockRow.id.userId = :userId and lockRow.id.movieId = :movieId")
    Optional<RatingMutationLockEntity> findForUpdate(
            @Param("userId") String userId, @Param("movieId") String movieId);
}
