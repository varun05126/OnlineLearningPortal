// OnlineLearningPortalApplication.java
// Spring Boot web app for an Online Learning Portal.
// Works with Spring Boot 3.x, Maven, and Java 17+.

package com.example.portal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.stereotype.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import jakarta.persistence.*;
import java.util.*;
import java.time.OffsetDateTime;
import java.util.concurrent.ConcurrentHashMap;

@SpringBootApplication
@EnableJpaRepositories(basePackages = "com.example.portal.repository")
@EntityScan(basePackages = "com.example.portal")
public class OnlineLearningPortalApplication {

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(OnlineLearningPortalApplication.class);
        Map<String, Object> props = new HashMap<>();
        props.put("spring.jpa.hibernate.ddl-auto", "update");
        props.put("spring.datasource.url", "jdbc:h2:file:./data/portaldb;DB_CLOSE_ON_EXIT=FALSE;AUTO_RECONNECT=TRUE");
        props.put("spring.h2.console.enabled", "true");
        props.put("spring.h2.console.path", "/h2-console");
        props.put("server.port", "8080");
        app.setDefaultProperties(props);
        app.run(args);
    }

    // ========== ENTITIES ==========

    @Entity
    @Table(name = "users")
    public static class User {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        public Long id;
        @Column(unique = true, nullable = false)
        public String username;
        @Column(unique = true, nullable = false)
        public String email;
        @Column(nullable = false)
        public String password;
        @Column(nullable = false)
        public String role; // ADMIN, INSTRUCTOR, STUDENT
        public OffsetDateTime createdAt = OffsetDateTime.now();

        public User() {}
        public User(String username, String email, String password, String role) {
            this.username = username;
            this.email = email;
            this.password = password;
            this.role = role;
        }
    }

    @Entity
    @Table(name = "courses")
    public static class Course {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        public Long id;
        public String title;
        @Column(length = 4000)
        public String description;
        @ManyToOne @JoinColumn(name = "instructor_id")
        public User instructor;
        public String category;
        public boolean published = false;
        public OffsetDateTime createdAt = OffsetDateTime.now();

        @OneToMany(mappedBy = "course", cascade = CascadeType.ALL, orphanRemoval = true)
        public List<Lesson> lessons = new ArrayList<>();

        public Course() {}
        public Course(String title, String description, User instructor, String category) {
            this.title = title;
            this.description = description;
            this.instructor = instructor;
            this.category = category;
        }
    }

    @Entity
    @Table(name = "lessons")
    public static class Lesson {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        public Long id;
        public String title;
        @Column(length = 8000)
        public String content;
        public Integer positionIndex;
        @ManyToOne @JoinColumn(name = "course_id")
        public Course course;

        public Lesson() {}
        public Lesson(String title, String content, Integer positionIndex, Course course) {
            this.title = title;
            this.content = content;
            this.positionIndex = positionIndex;
            this.course = course;
        }
    }

    @Entity
    @Table(name = "enrollments", uniqueConstraints = @UniqueConstraint(columnNames = {"course_id", "student_id"}))
    public static class Enrollment {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        public Long id;
        @ManyToOne @JoinColumn(name = "course_id")
        public Course course;
        @ManyToOne @JoinColumn(name = "student_id")
        public User student;
        public Double progress = 0.0;
        public OffsetDateTime enrolledAt = OffsetDateTime.now();

        public Enrollment() {}
        public Enrollment(Course course, User student) {
            this.course = course;
            this.student = student;
        }
    }

    @Entity
    @Table(name = "messages")
    public static class Message {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        public Long id;
        @ManyToOne @JoinColumn(name = "course_id")
        public Course course;
        @ManyToOne @JoinColumn(name = "author_id")
        public User author;
        @Column(length = 2000)
        public String content;
        public OffsetDateTime createdAt = OffsetDateTime.now();

        public Message() {}
        public Message(Course course, User author, String content) {
            this.course = course;
            this.author = author;
            this.content = content;
        }
    }

    // ========== SIMPLE AUTH ==========

    @Component
    public static class SimpleAuth {
        private final Map<String, Long> sessions = new ConcurrentHashMap<>();
        public String createToken(Long userId) {
            String token = UUID.randomUUID().toString();
            sessions.put(token, userId);
            return token;
        }
        public Optional<Long> userIdForToken(String token) {
            return Optional.ofNullable(sessions.get(token));
        }
        public void revoke(String token) { sessions.remove(token); }
    }

    // ========== REST API CONTROLLER ==========

    @RestController
    @RequestMapping("/api")
    @CrossOrigin
    public static class ApiController {
        private final com.example.portal.repository.UserRepository users;
        private final com.example.portal.repository.CourseRepository courses;
        private final com.example.portal.repository.LessonRepository lessons;
        private final com.example.portal.repository.EnrollmentRepository enrollments;
        private final com.example.portal.repository.MessageRepository messages;
        private final SimpleAuth auth;

        public ApiController(
            com.example.portal.repository.UserRepository users,
            com.example.portal.repository.CourseRepository courses,
            com.example.portal.repository.LessonRepository lessons,
            com.example.portal.repository.EnrollmentRepository enrollments,
            com.example.portal.repository.MessageRepository messages,
            SimpleAuth auth
        ) {
            this.users = users;
            this.courses = courses;
            this.lessons = lessons;
            this.enrollments = enrollments;
            this.messages = messages;
            this.auth = auth;
            seedDefaultUsers();
        }

        private void seedDefaultUsers() {
            if (users.count() == 0) {
                users.save(new User("admin", "admin@example.com", "adminpass", "ADMIN"));
                users.save(new User("alice", "alice@college.edu", "instructor", "INSTRUCTOR"));
            }
        }

        // ===== Authentication =====
        @PostMapping("/register")
        public ResponseEntity<?> register(@RequestBody Map<String, String> body) {
            String username = body.get("username");
            String email = body.get("email");
            String password = body.get("password");
            String role = body.getOrDefault("role", "STUDENT").toUpperCase();

            if (username == null || email == null || password == null)
                return ResponseEntity.badRequest().body(Map.of("error", "Missing fields"));

            if (users.findByUsername(username).isPresent())
                return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "Username exists"));
            if (users.findByEmail(email).isPresent())
                return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "Email exists"));

            User u = new User(username, email, password, role);
            users.save(u);
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", u.id, "username", u.username));
        }

        @PostMapping("/login")
        public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
            Optional<User> u = users.findByUsername(body.get("username"));
            if (u.isEmpty() || !u.get().password.equals(body.get("password")))
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid credentials"));
            String token = auth.createToken(u.get().id);
            return ResponseEntity.ok(Map.of("token", token, "id", u.get().id, "role", u.get().role));
        }

        // ===== Courses =====
        @GetMapping("/courses")
        public List<Course> listCourses() {
            return courses.findAll();
        }

        @PostMapping("/courses")
        public ResponseEntity<?> createCourse(@RequestHeader("X-Auth-Token") String token, @RequestBody Map<String, Object> body) {
            Optional<Long> uid = auth.userIdForToken(token);
            if (uid.isEmpty()) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
            User user = users.findById(uid.get()).orElseThrow();
            if (!List.of("ADMIN", "INSTRUCTOR").contains(user.role))
                return ResponseEntity.status(403).body(Map.of("error", "Not allowed"));

            Course c = new Course((String) body.get("title"), (String) body.get("description"), user, (String) body.get("category"));
            c.published = Boolean.parseBoolean(String.valueOf(body.getOrDefault("published", "false")));
            courses.save(c);
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", c.id));
        }

        // ===== Lessons =====
        @PostMapping("/courses/{id}/lessons")
        @Transactional
        public ResponseEntity<?> addLesson(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id, @RequestBody Map<String, Object> body) {
            Optional<Long> uid = auth.userIdForToken(token);
            if (uid.isEmpty()) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
            User user = users.findById(uid.get()).orElseThrow();
            Course c = courses.findById(id).orElseThrow();
            if (!List.of("ADMIN", "INSTRUCTOR").contains(user.role))
                return ResponseEntity.status(403).body(Map.of("error", "Forbidden"));
            Long count = lessons.countByCourseId(id);
            Lesson l = new Lesson((String) body.get("title"), (String) body.get("content"), count.intValue() + 1, c);
            c.lessons.add(l);
            courses.save(c);
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", l.id));
        }

        @GetMapping("/courses/{id}/lessons")
        public List<Lesson> getLessons(@PathVariable Long id) {
            return lessons.findByCourseIdOrderByPositionIndexAsc(id);
        }

        // ===== Enrollment =====
        @PostMapping("/courses/{id}/enroll")
        public ResponseEntity<?> enroll(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id) {
            Optional<Long> uid = auth.userIdForToken(token);
            if (uid.isEmpty()) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
            User student = users.findById(uid.get()).orElseThrow();
            if (!student.role.equals("STUDENT"))
                return ResponseEntity.status(403).body(Map.of("error", "Only students can enroll"));
            Course c = courses.findById(id).orElseThrow();
            if (enrollments.findByCourseIdAndStudentId(id, student.id).isPresent())
                return ResponseEntity.status(409).body(Map.of("error", "Already enrolled"));
            Enrollment e = new Enrollment(c, student);
            enrollments.save(e);
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("enrollmentId", e.id));
        }

        // ===== Messages =====
        @PostMapping("/courses/{id}/messages")
        public ResponseEntity<?> postMessage(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id, @RequestBody Map<String, String> body) {
            Optional<Long> uid = auth.userIdForToken(token);
            if (uid.isEmpty()) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
            User user = users.findById(uid.get()).orElseThrow();
            Course c = courses.findById(id).orElseThrow();
            Message m = new Message(c, user, body.get("content"));
            messages.save(m);
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", m.id));
        }

        @GetMapping("/courses/{id}/messages")
        public List<Message> getMessages(@PathVariable Long id) {
            return messages.findByCourseIdOrderByCreatedAtDesc(id);
        }
    }
}