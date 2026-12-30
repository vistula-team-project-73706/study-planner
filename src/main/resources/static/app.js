const PRIORITY_LABELS = { LOW: "Low", MEDIUM: "Medium", HIGH: "High" };
const STATUS_LABELS = { TODO: "To do", IN_PROGRESS: "In progress", DONE: "Done" };

const byId = (id) => document.getElementById(id);
const authForm = byId("auth-form");
const courseForm = byId("course-form");
const taskForm = byId("task-form");

let editedCourseId = null;
let editedTaskId = null;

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
  byId("task-list").replaceChildren();
}

async function showApp(username) {
  byId("current-user").textContent = username;
  byId("auth-section").hidden = true;
  byId("app-section").hidden = false;
  byId("user-area").hidden = false;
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
  await api("GET", "/api/health");
}));

// ---------- Tasks ----------

async function loadTasks() {
  const tasks = await api("GET", "/api/tasks");
  byId("task-list").replaceChildren(...tasks.map(createTaskElement));
  byId("empty-message").hidden = tasks.length > 0;
  showTimeLeft(tasks);
}

function showTimeLeft(tasks) {
  const hours = tasks
    .filter((task) => task.status !== "DONE")
    .reduce((sum, task) => sum + (task.estimatedHours ?? 0), 0);
  byId("time-left").textContent = `Study time left: ${hours} h`;
  byId("time-left").hidden = hours === 0;
}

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
