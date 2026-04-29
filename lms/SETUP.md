# Library Management System — Setup Guide

## Prerequisites
- Java 17+
- Maven 3.6+
- PostgreSQL 14+

---

## 1. Database Setup

### Create the database
```sql
CREATE DATABASE lms_db;
```

### Run the schema
```bash
psql -U postgres -d lms_db -f schema.sql
```

---

## 2. Configure Database Credentials

Edit `src/main/java/io/github/aryx4n/lms/db/DatabaseConnection.java`:

```java
private static final String URL      = "jdbc:postgresql://localhost:5432/lms_db";
private static final String USERNAME = "postgres";   // ← your PG username
private static final String PASSWORD = "postgres";   // ← your PG password
```

---

## 3. Run the Application

```bash
mvn compile exec:java
```

Open your browser at **http://localhost:3000**

---

## Project Structure

```
src/main/java/io/github/aryx4n/lms/
├── Main.java                          ← Entry point, wires everything
├── db/
│   └── DatabaseConnection.java        ← JDBC connection helper
├── models/
│   ├── Book.java                      ← Book POJO
│   ├── BookRepository.java            ← JDBC CRUD for books
│   ├── Student.java                   ← Student POJO
│   ├── StudentRepository.java         ← JDBC CRUD for students
│   ├── Issue.java                     ← Issue POJO (with overdue/fine logic)
│   └── IssueRepository.java           ← Transactional issue/return logic
├── controllers/
│   ├── DashboardController.java       ← Dashboard stats
│   ├── BookController.java            ← Book CRUD handlers
│   ├── StudentController.java         ← Student CRUD handlers
│   └── IssueController.java           ← Issue/Return handlers
└── routes/
    ├── DashboardRouter.java           ← Mounts at /
    ├── BookRouter.java                ← Mounts at /books
    ├── StudentRouter.java             ← Mounts at /students
    └── IssueRouter.java               ← Mounts at /issues

src/main/resources/templates/
├── dashboard.html                     ← Stats overview
├── books/
│   ├── list.html                      ← Book list + search/filter
│   └── form.html                      ← Add/edit book form
├── students/
│   ├── list.html                      ← Student list
│   └── form.html                      ← Add/edit student form
└── issues/
    ├── list.html                      ← All issue records + return action
    └── issue-form.html                ← Issue a book form
```

---

## URL Endpoints

| URL | Method | Description |
|-----|--------|-------------|
| `/` | GET | Dashboard |
| `/books` | GET | Book list (with search & filter) |
| `/books/add` | GET/POST | Add book |
| `/books/:id/edit` | GET/POST | Edit book |
| `/books/:id/delete` | POST | Delete book |
| `/students` | GET | Student list |
| `/students/add` | GET/POST | Add student |
| `/students/:id/edit` | GET/POST | Edit student |
| `/students/:id/delete` | POST | Delete student |
| `/issues` | GET | All issue records |
| `/issues/issue` | GET/POST | Issue a book |
| `/issues/:id/return` | POST | Return a book |

---

## Features Implemented

- ✅ **Book Management** — Add, edit, delete, search by title/author, filter by category
- ✅ **Student Management** — Add, edit, delete, list with avatar initials
- ✅ **Book Issuing** — Select student + book, set issue/due dates, prevent if stock = 0
- ✅ **Book Return** — Mark returned, auto-restore stock
- ✅ **Fine Calculation** — ₹5/day for late returns, auto-calculated on return
- ✅ **Overdue Tracking** — Highlighted in red on dashboard and issue list
- ✅ **Dashboard Stats** — Total/Available/Issued/Overdue books, total students
- ✅ **Search & Filter** — Books by title, author, category
- ✅ **Success/Error Alerts** — Styled notifications on all actions
- ✅ **Dark Mode UI** — Premium glassmorphism dark theme with TailwindCSS
- ✅ **Transactional Safety** — Issue/return operations are fully transactional
- ✅ **Input Validation** — Server-side validation with error display
