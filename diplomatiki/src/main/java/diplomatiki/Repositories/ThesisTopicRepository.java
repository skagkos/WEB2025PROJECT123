package diplomatiki.Repositories;

import diplomatiki.entity.Professor;
import diplomatiki.entity.ThesisTopic;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ThesisTopicRepository extends JpaRepository<ThesisTopic, Integer> {

    // Όλα τα θέματα συγκεκριμένου καθηγητή
    List<ThesisTopic> findByProfessor(Professor professor);

    // Όλα τα θέματα συγκεκριμένου καθηγητή (με σειρά φθίνουσα ανά id)
    List<ThesisTopic> findByProfessor_IdOrderByIdDesc(Integer professorId);

    // Όλα τα μη ανατεθειμένα
    List<ThesisTopic> findByAssignedFalse();

    // Διαθέσιμα (μη ανατεθειμένα) θέματα συγκεκριμένου καθηγητή
    List<ThesisTopic> findByProfessor_IdAndAssignedFalse(Integer professorId);
}
