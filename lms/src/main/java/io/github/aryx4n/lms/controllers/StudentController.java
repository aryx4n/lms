package io.github.aryx4n.lms.controllers;

import io.github.aryx4n.lms.models.Student;
import io.github.aryx4n.lms.models.StudentRepository;
import io.github.dhruvrawatdev.expressify.SimpleHandler;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StudentController {

    private final StudentRepository repo;

    public StudentController(StudentRepository repo) {
        this.repo = repo;
    }

    public SimpleHandler list() {
        return (req, res) -> {
            try {
                String query      = req.query("q", "");
                String department = req.query("department", "");

                List<Student> students    = repo.search(query, department);
                List<String>  departments = repo.findAllDepartments();

                Map<String, Object> model = new HashMap<>();
                model.put("students",    students);
                model.put("departments", departments);
                model.put("query",       query);
                model.put("selectedDept", department);
                model.put("activePage",  "students");

                String success = req.query("success");
                String error   = req.query("error");
                if (success != null) model.put("success", success);
                if (error   != null) model.put("error",   error);

                res.render("students/list", model);
            } catch (Exception e) {
                e.printStackTrace();
                res.status(500).send("Error: " + e.getMessage());
            }
        };
    }

    public SimpleHandler showAddForm() {
        return (req, res) -> {
            Map<String, Object> model = new HashMap<>();
            model.put("student", null);
            model.put("activePage", "students");
            res.render("students/form", model);
        };
    }

    public SimpleHandler create() {
        return (req, res) -> {
            try {
                String name       = req.body("name");
                String email      = req.body("email");
                String phone      = req.body("phone");
                String department = req.body("department");
                String password   = req.body("password");

                if (name == null || name.isBlank() || email == null || email.isBlank()) {
                    Map<String, Object> model = new HashMap<>();
                    model.put("error", "Name and Email are required.");
                    model.put("student", null);
                    model.put("activePage", "students");
                    res.status(400).render("students/form", model);
                    return;
                }

                repo.create(name.trim(), email.trim(),
                        phone != null ? phone.trim() : "",
                        department != null ? department.trim() : "",
                        password != null && !password.isBlank() ? password : "student123");
                res.redirect("/students?success=Student+added+successfully");
            } catch (Exception e) {
                e.printStackTrace();
                res.status(500).send("Error: " + e.getMessage());
            }
        };
    }

    public SimpleHandler showEditForm() {
        return (req, res) -> {
            try {
                int id = Integer.parseInt(req.param("id"));
                Student student = repo.findById(id);
                if (student == null) { res.status(404).send("Student not found"); return; }
                Map<String, Object> model = new HashMap<>();
                model.put("student", student);
                model.put("activePage", "students");
                res.render("students/form", model);
            } catch (Exception e) {
                e.printStackTrace();
                res.status(500).send("Error: " + e.getMessage());
            }
        };
    }

    public SimpleHandler update() {
        return (req, res) -> {
            try {
                int id            = Integer.parseInt(req.param("id"));
                String name       = req.body("name");
                String email      = req.body("email");
                String phone      = req.body("phone");
                String department = req.body("department");
                String password   = req.body("password");

                if (name == null || name.isBlank() || email == null || email.isBlank()) {
                    Student student = repo.findById(id);
                    Map<String, Object> model = new HashMap<>();
                    model.put("error", "Name and Email are required.");
                    model.put("student", student);
                    model.put("activePage", "students");
                    res.status(400).render("students/form", model);
                    return;
                }

                repo.update(id, name.trim(), email.trim(),
                        phone != null ? phone.trim() : "",
                        department != null ? department.trim() : "");

                // Only update password if a new one was provided
                if (password != null && !password.isBlank()) {
                    repo.updatePassword(id, password.trim());
                }

                res.redirect("/students?success=Student+updated+successfully");
            } catch (Exception e) {
                e.printStackTrace();
                res.status(500).send("Error: " + e.getMessage());
            }
        };
    }

    public SimpleHandler delete() {
        return (req, res) -> {
            try {
                int id = Integer.parseInt(req.param("id"));
                repo.delete(id);
                res.redirect("/students?success=Student+deleted+successfully");
            } catch (Exception e) {
                e.printStackTrace();
                res.status(500).send("Error: " + e.getMessage());
            }
        };
    }
}
