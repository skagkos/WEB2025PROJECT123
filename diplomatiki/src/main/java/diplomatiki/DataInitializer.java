package diplomatiki;

import diplomatiki.entity.User;
import diplomatiki.entity.Role;
import diplomatiki.entity.Professor;
import diplomatiki.Repositories.ProfessorRepository;
import diplomatiki.Repositories.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner migrateAndSeed(UserRepository userRepo,
                                            ProfessorRepository professorRepo,
                                            PasswordEncoder encoder) {
        return args -> {
            // 1) Μετατροπή υπαρχόντων plaintext passwords σε BCrypt
            userRepo.findAll().forEach(user -> {
                String pwd = user.getPassword();
                if (pwd != null &&
                        !pwd.startsWith("$2a$") &&
                        !pwd.startsWith("$2b$") &&
                        !pwd.startsWith("$2y$")) {
                    user.setPassword(encoder.encode(pwd));
                    userRepo.save(user);
                }
            });

            // 2) Demo Professor
            if (userRepo.findByUsername("prof1").isEmpty()) {
                User profUser = new User();
                profUser.setUsername("prof1");
                profUser.setEmail("prof1@example.com");
                profUser.setFirstName("Prof");
                profUser.setLastName("One");
                profUser.setRole(Role.professor);   // ✅ uppercase enum
                profUser.setPassword(encoder.encode("password"));
                profUser = userRepo.save(profUser);

                // Shared PK με users.user_id μέσω @MapsId
                Professor professor = new Professor();
                professor.setUser(profUser);
                professor.setFullName("Dr. Prof One");
                professor.setDepartment("Informatics");
                professorRepo.save(professor);
            }

            // 3) Demo Student User (αν θέλετε και Student entity, φτιάχνεται αντίστοιχα με @MapsId)
            if (userRepo.findByUsername("student1").isEmpty()) {
                User student = new User();
                student.setUsername("student1");
                student.setEmail("student1@example.com");
                student.setFirstName("Student");
                student.setLastName("One");
                student.setRole(Role.student);      // ✅ uppercase enum
                student.setPassword(encoder.encode("password"));
                userRepo.save(student);
            }

            // 4) Demo Secretary
            if (userRepo.findByUsername("sec1").isEmpty()) {
                User sec = new User();
                sec.setUsername("sec1");
                sec.setEmail("secretary@example.com");
                sec.setFirstName("Sec");
                sec.setLastName("One");
                sec.setRole(Role.secretary);        // ✅ uppercase enum
                sec.setPassword(encoder.encode("password"));
                userRepo.save(sec);
            }
        };
    }
}
