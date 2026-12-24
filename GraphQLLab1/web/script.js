const studentForm = document.getElementById("studentForm");
const studentName = document.getElementById("studentName");
const studentEmail = document.getElementById("studentEmail");
const studentList = document.getElementById("studentList");
const studentButton = document.getElementById("studentButton");
const cancelButton = document.getElementById("cancelButton");
const courseForm = document.getElementById("courseForm");
const courseName = document.getElementById("courseName");
const courseList = document.getElementById("courseList");
const courseButton = document.getElementById("courseButton");
const cancelCourseButton = document.getElementById("cancelCourseButton");
const enrollForm = document.getElementById("enrollForm");
const studentSelect = document.getElementById("studentSelect");
const courseSelect = document.getElementById("courseSelect");
const unenrollButton = document.getElementById("unenrollButton");
const searchIdForm = document.getElementById("searchIdForm");
const searchId = document.getElementById("searchId");
const searchNameForm = document.getElementById("searchNameForm");
const searchName = document.getElementById("searchName");
const studentResults = document.getElementById("studentResults");
const searchCourseForm = document.getElementById("searchCourseForm");
const searchCourseName = document.getElementById("searchCourseName");
const courseResults = document.getElementById("courseResults");
let editingId = null;
let editingCourseId = null;

async function graphql(query, variables) {
  const response = await fetch("/graphql", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ query, variables })
  });
  const result = await response.json();
  if (result.errors) {
    alert(result.errors[0].message.split("\n")[0]);
  }
  return result.data;
}

async function loadStudents() {
  const data = await graphql("{ students { id name email courses { name } } }");
  studentList.innerHTML = "";
  studentSelect.innerHTML = '<option value="">Select student</option>';
  for (const student of data.students) {
    const row = studentList.insertRow();
    row.insertCell().textContent = student.id;
    row.insertCell().textContent = student.name;
    row.insertCell().textContent = student.email;
    row.insertCell().textContent = student.courses.map(course => course.name).join(", ");
    studentSelect.add(new Option(student.name, student.id));
    const editButton = document.createElement("button");
    editButton.textContent = "Edit";
    editButton.addEventListener("click", () => startEditing(student));
    row.insertCell().appendChild(editButton);
  }
}

function startEditing(student) {
  editingId = Number(student.id);
  studentName.value = student.name;
  studentEmail.value = student.email;
  studentButton.textContent = "Save student";
  cancelButton.hidden = false;
}

function stopEditing() {
  editingId = null;
  studentForm.reset();
  studentButton.textContent = "Add student";
  cancelButton.hidden = true;
}

async function addStudent(name, email) {
  const data = await graphql(
    `mutation ($name: String!, $email: String!) {
       addStudent(name: $name, email: $email) { student { id } }
     }`,
    { name, email }
  );
  return data.addStudent;
}

async function updateStudent(id, name, email) {
  const data = await graphql(
    `mutation ($id: Int!, $name: String, $email: String) {
       updateStudent(id: $id, name: $name, email: $email) { student { id } }
     }`,
    { id, name, email }
  );
  return data.updateStudent;
}

async function loadCourses() {
  const data = await graphql("{ courses { id name } }");
  courseList.innerHTML = "";
  courseSelect.innerHTML = '<option value="">Select course</option>';
  for (const course of data.courses) {
    const row = courseList.insertRow();
    row.insertCell().textContent = course.id;
    row.insertCell().textContent = course.name;
    courseSelect.add(new Option(course.name, course.id));
    const editButton = document.createElement("button");
    editButton.textContent = "Edit";
    editButton.addEventListener("click", () => startEditingCourse(course));
    row.insertCell().appendChild(editButton);
  }
}

function startEditingCourse(course) {
  editingCourseId = Number(course.id);
  courseName.value = course.name;
  courseButton.textContent = "Save course";
  cancelCourseButton.hidden = false;
}

function stopEditingCourse() {
  editingCourseId = null;
  courseForm.reset();
  courseButton.textContent = "Add course";
  cancelCourseButton.hidden = true;
}

async function addCourse(name) {
  const data = await graphql(
    `mutation ($name: String!) {
       addCourse(name: $name) { course { id } }
     }`,
    { name }
  );
  return data.addCourse;
}

async function updateCourse(id, name) {
  const data = await graphql(
    `mutation ($id: Int!, $name: String!) {
       updateCourse(id: $id, name: $name) { course { id } }
     }`,
    { id, name }
  );
  return data.updateCourse;
}

async function enrollStudent(studentId, courseId) {
  const data = await graphql(
    `mutation ($studentId: Int!, $courseId: Int!) {
       enrollStudent(studentId: $studentId, courseId: $courseId) { student { id } }
     }`,
    { studentId, courseId }
  );
  return data.enrollStudent;
}

async function unenrollStudent(studentId, courseId) {
  const data = await graphql(
    `mutation ($studentId: Int!, $courseId: Int!) {
       unenrollStudent(studentId: $studentId, courseId: $courseId) { student { id } }
     }`,
    { studentId, courseId }
  );
  return data.unenrollStudent;
}

studentForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  const saved = editingId
    ? await updateStudent(editingId, studentName.value, studentEmail.value)
    : await addStudent(studentName.value, studentEmail.value);
  if (saved) {
    stopEditing();
    loadStudents();
  }
});

courseForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  const saved = editingCourseId
    ? await updateCourse(editingCourseId, courseName.value)
    : await addCourse(courseName.value);
  if (saved) {
    stopEditingCourse();
    loadCourses();
    loadStudents();
  }
});

enrollForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  const studentId = Number(studentSelect.value);
  const courseId = Number(courseSelect.value);
  const saved = event.submitter === unenrollButton
    ? await unenrollStudent(studentId, courseId)
    : await enrollStudent(studentId, courseId);
  if (saved) {
    enrollForm.reset();
    loadStudents();
  }
});

function showStudents(students) {
  studentResults.innerHTML = "";
  if (students.length === 0) {
    const cell = studentResults.insertRow().insertCell();
    cell.colSpan = 4;
    cell.textContent = "No students found";
  }
  for (const student of students) {
    const row = studentResults.insertRow();
    row.insertCell().textContent = student.id;
    row.insertCell().textContent = student.name;
    row.insertCell().textContent = student.email;
    row.insertCell().textContent = student.courses.map(course => course.name).join(", ");
  }
}

searchIdForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  const data = await graphql(
    `query ($id: Int!) {
       student(id: $id) { id name email courses { name } }
     }`,
    { id: Number(searchId.value) }
  );
  showStudents(data.student ? [data.student] : []);
});

searchNameForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  const data = await graphql(
    `query ($name: String!) {
       searchStudents(name: $name) { id name email courses { name } }
     }`,
    { name: searchName.value }
  );
  showStudents(data.searchStudents);
});

function showCourses(courses) {
  courseResults.innerHTML = "";
  if (courses.length === 0) {
    const cell = courseResults.insertRow().insertCell();
    cell.colSpan = 3;
    cell.textContent = "No courses found";
  }
  for (const course of courses) {
    const row = courseResults.insertRow();
    row.insertCell().textContent = course.id;
    row.insertCell().textContent = course.name;
    row.insertCell().textContent = course.students.map(student => student.name).join(", ");
  }
}

searchCourseForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  const data = await graphql(
    `query ($name: String!) {
       searchCourses(name: $name) { id name students { name } }
     }`,
    { name: searchCourseName.value }
  );
  showCourses(data.searchCourses);
});

cancelButton.addEventListener("click", stopEditing);
cancelCourseButton.addEventListener("click", stopEditingCourse);
loadStudents();
loadCourses();
