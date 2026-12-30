const PRIORITY_LABELS = { LOW: "Low", MEDIUM: "Medium", HIGH: "High" };
const STATUS_LABELS = { TODO: "To do", IN_PROGRESS: "In progress", DONE: "Done" };

const byId = (id) => document.getElementById(id);
const authForm = byId("auth-form");
const courseForm = byId("course-form");
const taskForm = byId("task-form");

let editedCourseId = null; // null means that the form creates a new course
let editedTaskId = null; // null means that the form creates a new task

// ---------- Communication with the REST API ----------

function csrfToken() {
  const cookie = document.cookie.split("; ").find((c) => c.startsWith("XSRF-TOKEN="));
  return cookie ? decodeURIComponent(cookie.split("=")[1]) : "";
}

async function api(method, path, body) {
  const options = { method, headers: { "X-XSRF-TOKEN": csrfToken() } };
  if (body instanceof URLSearchParams) {
    options.body = body;
  } else if (body) {
    options.headers["Content-Type"] = "application/json";
    options.body = JSON.stringify(body);
  }

  const response = await fetch(path, options);
  const text = await response.text();
  const data = text ? JSON.parse(text) : null;

  if (!response.ok) {
    const fieldErrors = Object.values(data?.fields ?? {}).join(". ");
    const error = new Error(fieldErrors || data?.message || "Something went wrong. Please try again.");
    error.status = response.status;
    throw error;
  }
  return data;
}

// Runs an action and shows its error, if there is one, at the top of the page.
async function run(action) {
  byId("message").hidden = true;
  try {
    await action();
  } catch (error) {
    if (error.status === 401 && !byId("app-section").hidden) {
      showLogin();
      showMessage("Your session has expired. Please log in again.");
    } else {
      showMessage(error.message);
    }
  }
}

function showMessage(text) {
  byId("message").textContent = text;
  byId("message").hidden = false;
}

// ---------- Login ----------

function showLogin() {
  byId("auth-section").hidden = false;
  byId("app-section").hidden = true;
  byId("user-area").hidden = true;
  byId("course-list").replaceChildren();
  byId("course-counts").replaceChildren();
  byId("task-list").replaceChildren();
}

async function showApp(username) {
  byId("current-user").textContent = username;
  byId("auth-section").hidden = true;
  byId("app-section").hidden = false;
  byId("user-area").hidden = false;
  byId("filter-search").value = "";
  byId("filter-status").value = "";
  byId("filter-course").value = "";
  resetCourseForm();
  resetTaskForm();
  await loadCourses();
  await loadTasks();
}

authForm.addEventListener("submit", (event) => {
  event.preventDefault();
  const username = authForm.username.value.trim();
  const password = authForm.password.value;

  run(async () => {
    if (event.submitter?.value === "register") {
      await api("POST", "/api/auth/register", { username, password });
    }
    try {
      await api("POST", "/api/auth/login", new URLSearchParams({ username, password }));
    } catch (error) {
      throw error.status === 401 ? new Error("Wrong username or password") : error;
    }
    authForm.reset();
    const user = await api("GET", "/api/auth/me");
    await showApp(user.username);
  });
});

byId("logout-button").addEventListener("click", () => run(async () => {
  await api("POST", "/api/auth/logout");
  showLogin();
  // Logout removes the CSRF cookie. Any GET request brings a new one for the next login.
  await api("GET", "/api/health");
}));

// ---------- Courses ----------

async function loadCourses() {
  const courses = await api("GET", "/api/courses");
  byId("course-list").replaceChildren(...courses.map(createCourseElement));
  byId("empty-courses").hidden = courses.length > 0;
  updateCourseSelect(courses);
}

function fillCourseSelect(select, emptyLabel, courses) {
  const previous = select.value;
  select.replaceChildren(createElement("option", emptyLabel));
  select.firstChild.value = "";
  for (const course of courses) {
    const option = createElement("option", course.name);
    option.value = String(course.id);
    select.append(option);
  }
  if (courses.some((course) => String(course.id) === previous)) {
    select.value = previous;
  }
}

function updateCourseSelect(courses) {
  fillCourseSelect(taskForm.courseId, "No course", courses);
  fillCourseSelect(byId("filter-course"), "All courses", courses);
}

function createCourseElement(course) {
  const item = createElement("li", "");
  item.append(createElement("span", course.name));
  const buttons = createElement("div", "", "buttons");
  buttons.append(
    createButton("Edit", "secondary", () => editCourse(course)),
    createButton("Delete", "danger", () => deleteCourse(course)));
  item.append(buttons);
  return item;
}

courseForm.addEventListener("submit", (event) => {
  event.preventDefault();
  const course = { name: courseForm.name.value };
  run(async () => {
    if (editedCourseId === null) {
      await api("POST", "/api/courses", course);
    } else {
      await api("PUT", `/api/courses/${editedCourseId}`, course);
    }
    resetCourseForm();
    await loadCourses();
    await loadTasks();
  });
});

function editCourse(course) {
  editedCourseId = course.id;
  courseForm.name.value = course.name;
  byId("course-form-title").textContent = "Edit course";
  byId("cancel-course-edit").hidden = false;
  courseForm.name.focus();
}

function resetCourseForm() {
  editedCourseId = null;
  courseForm.reset();
  byId("course-form-title").textContent = "Courses";
  byId("cancel-course-edit").hidden = true;
}

byId("cancel-course-edit").addEventListener("click", resetCourseForm);

function deleteCourse(course) {
  if (!confirm(`Delete course "${course.name}"? Its tasks will be kept.`)) {
    return;
  }
  run(async () => {
    await api("DELETE", `/api/courses/${course.id}`);
    if (editedCourseId === course.id) {
      resetCourseForm();
    }
    await loadCourses();
    await loadTasks();
  });
}

// ---------- Dashboard ----------

async function loadDashboard() {
  const dashboard = await api("GET", "/api/dashboard");
  byId("all-tasks").textContent = dashboard.allTasks;
  byId("finished-tasks").textContent = dashboard.finishedTasks;
  byId("overdue-tasks").textContent = dashboard.overdueTasks;
  byId("overdue-tasks").className = dashboard.overdueTasks > 0 ? "overdue" : "";

  // Without tasks the progress is 0, because dividing by 0 is not possible.
  const percent = dashboard.allTasks === 0
    ? 0
    : Math.round(dashboard.finishedTasks / dashboard.allTasks * 100);
  byId("progress-bar").value = percent;
  byId("progress-text").textContent = `${percent}% of tasks finished`;

  byId("course-counts").replaceChildren(...dashboard.courses.map((course) =>
    createElement("li", `${course.courseName}: ${course.taskCount}`)));
}

// ---------- Tasks ----------

// Called after every change of a task or course, so the dashboard is updated here too.
async function loadTasks() {
  const params = new URLSearchParams();
  const search = byId("filter-search").value.trim();
  const status = byId("filter-status").value;
  const courseId = byId("filter-course").value;
  if (search) params.set("search", search);
  if (status) params.set("status", status);
  if (courseId) params.set("courseId", courseId);

  const query = params.toString();
  const tasks = await api("GET", query ? `/api/tasks?${query}` : "/api/tasks");
  byId("task-list").replaceChildren(...tasks.map(createTaskElement));
  const empty = byId("empty-message");
  empty.textContent = query ? "No matching tasks." : "No tasks yet. Add your first one above.";
  empty.hidden = tasks.length > 0;
  showTimeLeft(tasks);
  await loadDashboard();
}

byId("filter-search").addEventListener("input", () => run(loadTasks));
byId("filter-status").addEventListener("change", () => run(loadTasks));
byId("filter-course").addEventListener("change", () => run(loadTasks));

function showTimeLeft(tasks) {
  const hours = tasks
    .filter((task) => task.status !== "DONE")
    .reduce((sum, task) => sum + (task.estimatedHours ?? 0), 0);
  byId("time-left").textContent = `Study time left: ${hours} h`;
  byId("time-left").hidden = hours === 0;
}

// textContent is used instead of innerHTML, so text typed by users is never run as HTML.
function createElement(tag, text, className = "") {
  const element = document.createElement(tag);
  element.textContent = text;
  element.className = className;
  return element;
}

function createButton(text, className, onClick) {
  const button = createElement("button", text, className);
  button.addEventListener("click", onClick);
  return button;
}

function today() {
  const now = new Date();
  const month = String(now.getMonth() + 1).padStart(2, "0");
  const day = String(now.getDate()).padStart(2, "0");
  return `${now.getFullYear()}-${month}-${day}`;
}

function createTaskElement(task) {
  const done = task.status === "DONE";
  const overdue = !done && task.dueDate && task.dueDate < today();

  const item = createElement("li", "", done ? "done" : "");
  item.append(createElement("h3", task.title));
  if (task.courseName) {
    item.append(createElement("p", `Course: ${task.courseName}`, "details"));
  }
  if (task.description) {
    item.append(createElement("p", task.description));
  }
  item.append(createElement("p",
    `${STATUS_LABELS[task.status]} · ${PRIORITY_LABELS[task.priority]} priority`, "details"));
  if (task.dueDate) {
    item.append(createElement("p",
      `Deadline: ${task.dueDate}${overdue ? " (overdue)" : ""}`, overdue ? "overdue" : "details"));
  }
  if (task.estimatedHours) {
    item.append(createElement("p", `Study time: ${task.estimatedHours} h`, "details"));
  }

  const buttons = createElement("div", "", "buttons");
  if (!done) {
    buttons.append(createButton("Mark as done", "", () => markAsDone(task)));
  }
  buttons.append(
    createButton("Edit", "secondary", () => editTask(task)),
    createButton("Delete", "danger", () => deleteTask(task)));
  item.append(buttons);
  return item;
}

taskForm.addEventListener("submit", (event) => {
  event.preventDefault();
  const task = {
    title: taskForm.title.value,
    description: taskForm.description.value,
    dueDate: taskForm.dueDate.value || null,
    priority: taskForm.priority.value,
    status: taskForm.status.value,
    estimatedHours: taskForm.estimatedHours.value ? Number(taskForm.estimatedHours.value) : null,
    courseId: taskForm.courseId.value ? Number(taskForm.courseId.value) : null,
  };
  run(async () => {
    if (editedTaskId === null) {
      await api("POST", "/api/tasks", task);
    } else {
      await api("PUT", `/api/tasks/${editedTaskId}`, task);
    }
    resetTaskForm();
    await loadTasks();
  });
});

function editTask(task) {
  editedTaskId = task.id;
  taskForm.title.value = task.title;
  taskForm.description.value = task.description ?? "";
  taskForm.courseId.value = task.courseId ?? "";
  taskForm.dueDate.value = task.dueDate ?? "";
  taskForm.priority.value = task.priority;
  taskForm.status.value = task.status;
  taskForm.estimatedHours.value = task.estimatedHours ?? "";
  byId("form-title").textContent = "Edit task";
  byId("cancel-edit").hidden = false;
  taskForm.title.focus();
}

function resetTaskForm() {
  editedTaskId = null;
  taskForm.reset();
  byId("form-title").textContent = "New task";
  byId("cancel-edit").hidden = true;
}

byId("cancel-edit").addEventListener("click", resetTaskForm);

function markAsDone(task) {
  run(async () => {
    await api("PUT", `/api/tasks/${task.id}`, { ...task, status: "DONE" });
    await loadTasks();
  });
}

function deleteTask(task) {
  if (!confirm(`Delete "${task.title}"?`)) {
    return;
  }
  run(async () => {
    await api("DELETE", `/api/tasks/${task.id}`);
    if (editedTaskId === task.id) {
      resetTaskForm();
    }
    await loadTasks();
  });
}

// ---------- Start ----------

run(async () => {
  try {
    const user = await api("GET", "/api/auth/me");
    await showApp(user.username);
  } catch (error) {
    if (error.status !== 401) {
      throw error;
    }
    showLogin();
  }
});