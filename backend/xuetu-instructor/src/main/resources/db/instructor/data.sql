-- Demonstration accounts. INSERT IGNORE preserves edited profiles and existing user data.
INSERT IGNORE INTO student(username, display_name, phone, email, password_salt, password_hash)
VALUES
    ('teacher', '王老师', '13800009001', 'teacher@example.com',
     'xuetu-teacher-wang', '995966986d31b4767cb7eb42642f0e5e52b8929929e6b81a17303046df82670a'),
    ('teacher_zhao', '赵老师', '13800009002', 'teacher_zhao@example.com',
     'xuetu-teacher-zhao', 'e0be4fb2ade6825a9265e3a429d72955200d253becd910308ae70fb7ebc8d9a8');

INSERT IGNORE INTO student_role(student_id, role)
SELECT id, 'TEACHER'
FROM student
WHERE (username = 'teacher' AND password_salt = 'xuetu-teacher-wang')
   OR (username = 'teacher_zhao' AND password_salt = 'xuetu-teacher-zhao');

INSERT IGNORE INTO student_account_setting(
    student_id, enabled, session_version, bio, learning_goal, created_at, updated_at
)
SELECT s.id, TRUE, 0, '', '', NOW(), NOW()
FROM student s
JOIN student_role r ON r.student_id = s.id AND r.role = 'TEACHER'
WHERE s.username IN ('teacher', 'teacher_zhao');

INSERT IGNORE INTO instructor_profile(
    account_id, display_name, specialty, bio, status, created_at, updated_at
)
SELECT
    s.id,
    s.display_name,
    CASE s.username WHEN 'teacher' THEN 'AI 智能办公' ELSE 'Java 全栈开发' END,
    CASE s.username WHEN 'teacher' THEN '负责 AI 办公技能及业务自动化教学。'
                    ELSE '负责 Java 企业级应用与 Spring Boot 项目实训。' END,
    'ACTIVE', NOW(), NOW()
FROM student s
JOIN student_role r ON r.student_id = s.id AND r.role = 'TEACHER'
WHERE s.username IN ('teacher', 'teacher_zhao');

-- The nullable assignment row records explicit unassignments across application restarts.
INSERT IGNORE INTO instructor_class(class_id, instructor_id, assigned_at)
SELECT c.id, p.id, NOW()
FROM training_class c
JOIN instructor_profile p ON p.display_name = c.instructor
JOIN student s ON s.id = p.account_id
WHERE (s.username = 'teacher' AND c.id IN (105, 106, 107))
   OR (s.username = 'teacher_zhao' AND c.id = 101);
