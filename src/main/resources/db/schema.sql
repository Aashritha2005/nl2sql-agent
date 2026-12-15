CREATE TABLE departments (
  id INTEGER PRIMARY KEY,
  name TEXT NOT NULL UNIQUE,
  building TEXT NOT NULL
);

CREATE TABLE instructors (
  id INTEGER PRIMARY KEY,
  name TEXT NOT NULL,
  email TEXT NOT NULL UNIQUE,
  department_id INTEGER NOT NULL REFERENCES departments(id)
);

CREATE TABLE courses (
  id INTEGER PRIMARY KEY,
  code TEXT NOT NULL UNIQUE,
  title TEXT NOT NULL,
  credits INTEGER NOT NULL,
  department_id INTEGER NOT NULL REFERENCES departments(id),
  instructor_id INTEGER REFERENCES instructors(id)
);

CREATE TABLE students (
  id INTEGER PRIMARY KEY,
  roll_no TEXT NOT NULL UNIQUE,
  name TEXT NOT NULL,
  batch INTEGER NOT NULL,
  cgpa REAL NOT NULL,
  department_id INTEGER NOT NULL REFERENCES departments(id),
  city TEXT NOT NULL
);

CREATE TABLE enrollments (
  id INTEGER PRIMARY KEY,
  student_id INTEGER NOT NULL REFERENCES students(id),
  course_id INTEGER NOT NULL REFERENCES courses(id),
  semester TEXT NOT NULL,
  marks INTEGER,
  grade TEXT,
  UNIQUE (student_id, course_id, semester)
);
