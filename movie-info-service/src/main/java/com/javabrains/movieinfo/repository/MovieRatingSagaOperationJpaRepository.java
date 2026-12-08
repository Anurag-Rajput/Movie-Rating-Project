package com.javabrains.movieinfo.repository;

import com.javabrains.movieinfo.entity.MovieRatingSagaOperationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovieRatingSagaOperationJpaRepository
        extends JpaRepository<MovieRatingSagaOperationEntity, String> {
}
