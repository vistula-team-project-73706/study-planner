package com.studyplanner.task;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface TaskRepository extends JpaRepository<Task, Long> {

    /** Nearest deadline first, tasks without a deadline at the end. */
    @Query("""
            SELECT t FROM Task t
            LEFT JOIN FETCH t.course
            WHERE t.user.username = :username
            ORDER BY t.dueDate ASC NULLS LAST, t.id ASC
            """)
    List<Task> findAllForUser(String username);

    /** Also checks the owner, so users cannot open tasks of other people. */
    Optional<Task> findByIdAndUserUsername(Long id, String username);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Task t SET t.course = null WHERE t.course.id = :courseId")
    void clearCourse(Long courseId);
}
