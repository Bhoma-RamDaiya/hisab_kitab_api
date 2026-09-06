package com.hisabkitab.backend.location.infrastructure;

import com.hisabkitab.backend.location.domain.StateEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface StateRepository extends JpaRepository<StateEntity, Long> {
    List<StateEntity> findByCountryId(Long countryId);
}
