Build a **Library Management System** using the following stack:

* Backend: Java using my custom framework **Expressify** (refer to docs folder)
* Template Engine: Thymeleaf
* Database: PostgreSQL
* Database Access: JDBC (no ORM)
* UI Styling: TailwindCSS

Follow clean architecture and strict folder structure:

* models/
* controllers/
* routes/
* templates/

---

## 🏗️ Architecture Rules

* Use MVC pattern
* Controllers handle request/response
* Models represent DB entities
* Routes define endpoints (Expressify style)
* JDBC used for all DB operations (DAO logic inside models or separate helpers)

---

## 🔹 Core Features

### 📚 Book Management

* Add Book (title, author, category, quantity)
* Update Book
* Delete Book
* Search Book (title, author)

---

### 👨‍🎓 Student Management

* Add Student
* View Student Details
* Update Student
* Delete Student

---

### 🔄 Issue / Return System (CRITICAL)

#### Issue Book:

* Select Student (dropdown)
* Select Book (dropdown)
* Issue Date
* Due Date
* Reduce available quantity
* Prevent issuing if stock = 0

#### Return Book:

* Mark as returned
* Increase quantity
* Store return date

---

## 🚀 Intermediate Features

### ⏰ Due Tracking

* Show overdue books
* Highlight overdue rows (Tailwind: red background)

---

### 💰 Fine System

* ₹5 per day late (configurable)
* Auto-calculate fine on return
* Display fine in UI

---

### 📊 Dashboard

Show:

* Total Books
* Issued Books
* Available Books
* Overdue Books

---

### 🔎 Search & Filters

* Search by title, author
* Filter by category

---

## 🗄️ PostgreSQL (JDBC REQUIRED)

Tables:

* books
* students
* issues

Requirements:

* Primary keys
* Foreign keys (book_id, student_id)
* Quantity tracking
* Indexed search columns

---

## 🧩 Expressify Usage

* Define routes in routes/ folder
* Controllers in controllers/
* Follow Expressify request/response flow
* Use middleware if available

---

## 🎨 UI (Thymeleaf + TailwindCSS)

* Use TailwindCSS for styling (CDN or build setup)
* Responsive UI

Pages:

* Dashboard
* Books (list + add/edit form)
* Students (list + add/edit form)
* Issue Records

UI Features:

* Tables styled with Tailwind
* Forms with validation
* Navbar for navigation
* Highlight overdue rows in red
* Show fine amount clearly

---

## ⚙️ Constraints

* No Spring Boot
* No Hibernate / JPA
* Only JDBC
* Clean modular code
* Follow folder structure strictly

---

## ⭐ Bonus

* Pagination
* Input validation
* Success/error alerts (Tailwind alerts)

---

## 📦 Output Required

Generate:

1. Project folder structure
2. PostgreSQL schema (SQL)
3. Models (JDBC logic)
4. Controllers
5. Routes (Expressify style)
6. Thymeleaf templates with TailwindCSS
7. Setup instructions
