package com.javabrains.movieinfo.repository;

import com.javabrains.movieinfo.entity.MovieRatingContributionEntity;
import com.javabrains.movieinfo.entity.MovieRatingKey;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MovieRatingContributionJpaRepository
        extends JpaRepository<MovieRatingContributionEntity, MovieRatingKey> {
    Optional<MovieRatingContributionEntity> findByIdUserIdAndIdMovieId(String userId, String movieId);

    @Query("select COALESCE(AVG(contribution.rating), 0.0) as averageRating, "
            + "COUNT(contribution) as ratingCount "
            + "from MovieRatingContributionEntity contribution where contribution.id.movieId = :movieId")
    MovieRatingAggregate getAggregateForMovie(@Param("movieId") String movieId);
}
