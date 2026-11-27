package com.task.report.repository;

import com.task.report.entity.Visitor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VisitorRepository
        extends JpaRepository<Visitor, Long> {

    List<Visitor> findAllByOrderByIdAsc();
}