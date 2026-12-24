package com.stream.stream.error.repository;

import com.stream.stream.error.entity.ErrorLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ErrorLogRepo extends JpaRepository<ErrorLogEntity, Long> {
}
