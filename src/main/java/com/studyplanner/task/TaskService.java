package com.studyplanner.task;

import com.studyplanner.course.Course;
import com.studyplanner.course.CourseRepository;
import com.studyplanner.error.NotFoundException;
import com.studyplanner.user.User;
import com.studyplanner.user.UserRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TaskService {

    private final TaskRepository tasks;
    private final UserRepository users;
    private final CourseRepository courses;

    public TaskService(TaskRepository tasks, UserRepository users, CourseRepository courses) {
        this.tasks = tasks;
        this.users = users;
        this.courses = courses;
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> findAll(String username, String search, TaskStatus status, Long courseId) {
        String pattern = (search == null || search.isBlank())
                ? "%"
                : "%" + search.trim().toLowerCase() + "%";
        return tasks.findAllForUser(username, pattern, status, courseId).stream()
                .map(TaskResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public TaskResponse findOne(Long id, String username) {
        return TaskResponse.from(getOwnTask(id, username));
    }

    public TaskResponse create(TaskRequest request, String username) {
        User user = users.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("User not found"));
        Task task = new Task(user);
        copyFields(request, task, username);
        return TaskResponse.from(tasks.save(task));
    }

    public TaskResponse update(Long id, TaskRequest request, String username) {
        // The changed task is saved automatically when the transaction ends.
        Task task = getOwnTask(id, username);
        copyFields(request, task, username);
        return TaskResponse.from(task);
    }

    public void delete(Long id, String username) {
        tasks.delete(getOwnTask(id, username));
    }

    private Task getOwnTask(Long id, String username) {
        return tasks.findByIdAndUserUsername(id, username)
                .orElseThrow(() -> new NotFoundException("Task not found"));
    }

    private void copyFields(TaskRequest request, Task task, String username) {
        task.setTitle(request.title().trim());
        task.setDescription(request.description());
        task.setDueDate(request.dueDate());
        task.setPriority(request.priority());
        task.setStatus(request.status());
        task.setEstimatedHours(request.estimatedHours());
        Course course = null;
        if (request.courseId() != null) {
            course = courses.findByIdAndUserUsername(request.courseId(), username)
                    .orElseThrow(() -> new NotFoundException("Course not found"));
        }
        task.setCourse(course);
    }
}