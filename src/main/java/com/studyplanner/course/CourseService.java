package com.studyplanner.course;

import com.studyplanner.error.NotFoundException;
import com.studyplanner.task.TaskRepository;
import com.studyplanner.user.User;
import com.studyplanner.user.UserRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CourseService {

    private final CourseRepository courses;
    private final UserRepository users;
    private final TaskRepository tasks;

    public CourseService(CourseRepository courses, UserRepository users, TaskRepository tasks) {
        this.courses = courses;
        this.users = users;
        this.tasks = tasks;
    }

    @Transactional(readOnly = true)
    public List<CourseResponse> findAll(String username) {
        return courses.findByUserUsernameOrderByNameAscIdAsc(username).stream()
                .map(CourseResponse::from)
                .toList();
    }

    public CourseResponse create(CourseRequest request, String username) {
        User user = users.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("User not found"));
        Course course = new Course(user);
        course.setName(request.name().trim());
        return CourseResponse.from(courses.save(course));
    }

    public CourseResponse update(Long id, CourseRequest request, String username) {
        Course course = getOwnCourse(id, username);
        course.setName(request.name().trim());
        return CourseResponse.from(course);
    }

    public void delete(Long id, String username) {
        Course course = getOwnCourse(id, username);
        tasks.clearCourse(course.getId());
        courses.delete(course);
    }

    private Course getOwnCourse(Long id, String username) {
        return courses.findByIdAndUserUsername(id, username)
                .orElseThrow(() -> new NotFoundException("Course not found"));
    }
}
