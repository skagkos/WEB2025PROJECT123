package diplomatiki.Repositories;

import diplomatiki.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, Integer> {

    // Μέσω της σχέσης @OneToOne private User user; (MapsId)
    Optional<Student> findByUser_Id(Integer id);
    // ⚠️ Αν στο User έχεις Long id, άλλαξε σε Long

    // Εναλλακτικά, κατευθείαν από username του User
    Optional<Student> findByUser_Username(String username);

    // Αναζήτηση με ΑΜ
    Optional<Student> findByAm(String am);

    // Auto-complete: μέχρι 10 αποτελέσματα με AM ή Ονοματεπώνυμο
    List<Student> findTop10ByAmContainingIgnoreCaseOrFullNameContainingIgnoreCase(String am, String fullName);

    // Αναζήτηση με fullName (case-insensitive) - χρήσιμο για import/fallback
    Optional<Student> findByFullNameIgnoreCase(String fullName);
}
