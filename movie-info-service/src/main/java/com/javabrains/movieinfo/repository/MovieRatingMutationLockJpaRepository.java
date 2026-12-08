package com.javabrains.movieinfo.repository;

import com.javabrains.movieinfo.entity.MovieRatingKey;
import com.javabrains.movieinfo.entity.MovieRatingMutationLockEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MovieRatingMutationLockJpaRepository
        extends JpaRepository<MovieRatingMutationLockEntity, MovieRatingKey> {
    @Modifying
    @Query(value = "MERGE INTO movie_rating_mutation_locks (user_id, movie_id) "
            + "KEY (user_id, movie_id) VALUES (:userId, :movieId)", nativeQuery = true)
    int ensureLock(@Param("userId") String userId, @Param("movieId") String movieId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select lockRow from MovieRatingMutationLockEntity lockRow "
            + "where lockRow.id.userId = :userId and lockRow.id.movieId = :movieId")
    Optional<MovieRatingMutationLockEntity> findForUpdate(
            @Param("userId") String userId, @Param("movieId") String movieId);
}
