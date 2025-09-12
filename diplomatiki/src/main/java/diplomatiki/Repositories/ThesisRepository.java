// src/main/java/diplomatiki/Repositories/ThesisRepository.java
package diplomatiki.Repositories;

import diplomatiki.entity.Professor;
import diplomatiki.entity.Student;
import diplomatiki.entity.Thesis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ThesisRepository extends JpaRepository<Thesis, Integer> {

    List<Thesis> findByTopic_Professor(Professor professor);

    List<Thesis> findByStatus(String status);

    long countByTopic_Professor(Professor professor);

    List<Thesis> findByTopic_ProfessorAndStatusIgnoreCase(Professor professor, String status);

    List<Thesis> findByStudentAndStatusIn(Student student, List<String> statuses);

    // Χρησιμοποιούνται στο GrammateiaThesisService.findExisting(...)
    Optional<Thesis> findByStudent_IdAndTopic_Id(Integer studentId, Integer topicId);

    Optional<Thesis> findFirstByStudent_IdOrderByIdDesc(Integer studentId);

    // Για προβολή πολλαπλών καταστάσεων (ταξινόμηση κατά ημερομηνία ανάθεσης, φθίνουσα)
    List<Thesis> findByStatusInOrderByAssignmentDateDesc(List<String> statuses);
}
