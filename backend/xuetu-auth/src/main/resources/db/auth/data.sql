INSERT IGNORE INTO student (id,username,display_name,phone,email,password_salt,password_hash) VALUES
(1,'student','林小满','13800001234','student@example.com','xuetu-demo-1','95c0bdd82f515b1ee111ba28dd1b8dc56552352ccabe318262ec795e286290a7'),
(2,'student2','陈同学','13800005678','student2@example.com','xuetu-demo-2','981d927a72883f28922fb9396d43e90fa04b1dce5d4ccc65165ea9757b1f87ae');

INSERT IGNORE INTO student(id,username,display_name,phone,email,password_salt,password_hash) VALUES
(99,'admin','教务管理员','13800009999','admin@example.com','xuetu-admin','e81779bece9a0d7a773486155ea74b24cee93bceb2851bc59b0523bd19c8c420');

INSERT IGNORE INTO student_role(student_id,role) VALUES (99,'ADMIN');
