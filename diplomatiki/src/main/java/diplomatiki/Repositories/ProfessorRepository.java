// src/main/java/diplomatiki/Repositories/ProfessorRepository.java
package diplomatiki.Repositories;

import diplomatiki.entity.Professor;
import diplomatiki.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProfessorRepository extends JpaRepository<Professor, Integer> {
    Optional<Professor> findByUser(User user);

    // ΝΕΟ: import με βάση full_name
    Optional<Professor> findByFullNameIgnoreCase(String fullName);
}
