package diplomatiki.Repositories;

import diplomatiki.entity.Professor;
import diplomatiki.entity.ThesisTopic;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ThesisTopicRepository extends JpaRepository<ThesisTopic, Integer> {

    List<ThesisTopic> findByProfessor(Professor professor);

    List<ThesisTopic> findByProfessor_IdOrderByIdDesc(Integer professorId);

    List<ThesisTopic> findByAssignedFalse();

    // διαθέσιμα (μη ανατεθειμένα) θέματα του συνδεδεμένου καθηγητή
    List<ThesisTopic> findByProfessor_IdAndAssignedFalse(Integer professorId);
}
