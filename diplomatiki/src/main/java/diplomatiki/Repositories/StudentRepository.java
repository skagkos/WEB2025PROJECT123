// src/main/java/diplomatiki/Repositories/StudentRepository.java
package diplomatiki.Repositories;

import diplomatiki.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Integer> {

    Optional<Student> findByAm(String am);

    // auto-complete: μέχρι 10 αποτελέσματα με AM ή Ονοματεπώνυμο
    List<Student> findTop10ByAmContainingIgnoreCaseOrFullNameContainingIgnoreCase(String am, String fullName);

    // ΝΕΟ: για import fallback
    Optional<Student> findByFullNameIgnoreCase(String fullName);
}
