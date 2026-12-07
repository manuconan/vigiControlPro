package com.manuel.vigicontrol.patrol;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PatrolPointRepository extends JpaRepository<PatrolPointEntity, Long> {

    List<PatrolPointEntity> findAllByOrderByPositionAscNameAsc();

    List<PatrolPointEntity> findByActiveTrueOrderByPositionAscNameAsc();

    long countByActiveTrue();
}
