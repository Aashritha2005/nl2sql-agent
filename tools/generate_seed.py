"""Writes src/main/resources/db/seed.sql. Deterministic: same output every run.
All people in the data are invented; nothing here is a real student record."""

import random

random.seed(7)

DEPARTMENTS = [
    (1, "Computer Science and Engineering", "Block A"),
    (2, "Information Technology", "Block B"),
    (3, "Electronics and Communication Engineering", "Block C"),
    (4, "Electrical and Electronics Engineering", "Block C"),
    (5, "Mechanical Engineering", "Block D"),
    (6, "Civil Engineering", "Block E"),
]

INSTRUCTORS = [
    (1, "Anitha Reddy", "anitha.reddy@college.example", 1),
    (2, "Suresh Babu", "suresh.babu@college.example", 1),
    (3, "Kavitha Rao", "kavitha.rao@college.example", 2),
    (4, "Ramesh Naidu", "ramesh.naidu@college.example", 3),
    (5, "Lakshmi Prasad", "lakshmi.prasad@college.example", 4),
    (6, "Venkat Srinivas", "venkat.srinivas@college.example", 5),
    (7, "Padma Sree", "padma.sree@college.example", 6),
    (8, "Kiran Kumar", "kiran.kumar@college.example", 1),
    (9, "Swathi Menon", "swathi.menon@college.example", 2),
    (10, "Harish Chowdary", "harish.chowdary@college.example", 3),
]

COURSES = [
    (1, "CSE101", "Programming in C", 4, 1, 1),
    (2, "CSE201", "Data Structures", 4, 1, 2),
    (3, "CSE301", "Database Systems", 3, 1, 8),
    (4, "CSE302", "Operating Systems", 3, 1, 2),
    (5, "CSE303", "Computer Networks", 3, 1, 8),
    (6, "CSE401", "Machine Learning", 3, 1, 1),
    (7, "IT201", "Web Technologies", 3, 2, 3),
    (8, "IT202", "Software Engineering", 3, 2, 9),
    (9, "IT301", "Cloud Computing", 3, 2, 9),
    (10, "ECE201", "Digital Electronics", 4, 3, 4),
    (11, "ECE301", "Signals and Systems", 3, 3, 10),
    (12, "EEE201", "Electrical Machines", 4, 4, 5),
    (13, "MEC201", "Thermodynamics", 3, 5, 6),
    (14, "CIV201", "Surveying", 3, 6, 7),
]

FIRST = ["Aarav", "Bhavya", "Charan", "Divya", "Eshwar", "Farhana", "Ganesh", "Harshini",
         "Ishaan", "Jahnavi", "Karthik", "Lahari", "Manoj", "Nandini", "Omkar", "Pranavi",
         "Rahul", "Sahithi", "Tejaswi", "Uday", "Varun", "Yamini", "Abhinav", "Bhavana",
         "Chetan", "Deepika", "Gowtham", "Harika", "Imran", "Keerthi", "Naveen", "Pooja",
         "Rithika", "Sandeep", "Tanvi", "Vivek"]
LAST = ["Reddy", "Sharma", "Rao", "Kumar", "Naidu", "Iyer", "Patel", "Verma", "Chowdary",
        "Menon", "Das", "Joshi", "Kulkarni", "Nair", "Pillai", "Gupta"]
CITIES = ["Hyderabad", "Vijayawada", "Guntur", "Warangal", "Visakhapatnam", "Tirupati",
          "Karimnagar", "Nizamabad", "Ongole", "Kurnool", "Hyderabad", "Hyderabad"]

COURSES_BY_DEPT = {}
for course in COURSES:
    COURSES_BY_DEPT.setdefault(course[4], []).append(course[0])

def grade_for(marks):
    if marks >= 90:
        return "A+"
    if marks >= 80:
        return "A"
    if marks >= 70:
        return "B"
    if marks >= 60:
        return "C"
    if marks >= 50:
        return "D"
    return "F"

lines = []
lines.append("INSERT INTO departments (id, name, building) VALUES")
lines.append(",\n".join("  (%d, '%s', '%s')" % d for d in DEPARTMENTS) + ";")
lines.append("")
lines.append("INSERT INTO instructors (id, name, email, department_id) VALUES")
lines.append(",\n".join("  (%d, '%s', '%s', %d)" % i for i in INSTRUCTORS) + ";")
lines.append("")
lines.append("INSERT INTO courses (id, code, title, credits, department_id, instructor_id) VALUES")
lines.append(",\n".join("  (%d, '%s', '%s', %d, %d, %d)" % c for c in COURSES) + ";")
lines.append("")

students = []
enrollments = []
used_names = set()
for idx in range(36):
    sid = idx + 1
    while True:
        name = "%s %s" % (random.choice(FIRST), random.choice(LAST))
        if name not in used_names:
            used_names.add(name)
            break
    dept = random.choice([1, 1, 1, 2, 2, 3, 3, 4, 5, 6])
    batch = random.choice([2023, 2023, 2024, 2024, 2025])
    cgpa = round(random.uniform(6.1, 9.6), 2)
    roll = "23R01A%02d%02d" % (dept * 10, sid)
    city = random.choice(CITIES)
    students.append((sid, roll, name, batch, cgpa, dept, city))

    pool = list(COURSES_BY_DEPT.get(dept, []))
    pool += [1, 2]
    picked = []
    for course_id in pool:
        if course_id not in picked:
            picked.append(course_id)
    picked = picked[: random.randint(4, 5)]
    semester = random.choice(["2025-ODD", "2026-EVEN"])
    for course_id in picked:
        marks = random.randint(35, 99)
        enrollments.append((sid, course_id, semester, marks, grade_for(marks)))

lines.append("INSERT INTO students (id, roll_no, name, batch, cgpa, department_id, city) VALUES")
lines.append(",\n".join(
    "  (%d, '%s', '%s', %d, %.2f, %d, '%s')" % s for s in students) + ";")
lines.append("")
lines.append("INSERT INTO enrollments (id, student_id, course_id, semester, marks, grade) VALUES")
lines.append(",\n".join(
    "  (%d, %d, %d, '%s', %d, '%s')" % (i + 1, e[0], e[1], e[2], e[3], e[4])
    for i, e in enumerate(enrollments)) + ";")

with open("src/main/resources/db/seed.sql", "w") as handle:
    handle.write("\n".join(lines) + "\n")

print("students:", len(students), "enrollments:", len(enrollments))
