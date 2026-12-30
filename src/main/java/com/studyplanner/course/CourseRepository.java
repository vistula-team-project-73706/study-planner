package com.studyplanner.course;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseRepository extends JpaRepository<Course, Long> {

    List<Course> findByUserUsernameOrderByNameAscIdAsc(String username);

    Optional<Course> findByIdAndUserUsername(Long id, String username);
}
