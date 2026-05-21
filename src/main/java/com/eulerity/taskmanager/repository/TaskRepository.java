package com.eulerity.taskmanager.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.eulerity.taskmanager.domain.Task;

public interface TaskRepository extends JpaRepository<Task, Long> {
}