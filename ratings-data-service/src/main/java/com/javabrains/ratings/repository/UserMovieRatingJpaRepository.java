package com.javabrains.ratings.repository;

import com.javabrains.ratings.entity.UserMovieRatingEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserMovieRatingJpaRepository extends JpaRepository<UserMovieRatingEntity, Long> {
    List<UserMovieRatingEntity> findByUserIdOrderById(String userId);

    Optional<UserMovieRatingEntity> findByUserIdAndMovieId(String userId, String movieId);
}
