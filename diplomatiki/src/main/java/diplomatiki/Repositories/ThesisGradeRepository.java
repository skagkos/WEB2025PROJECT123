package diplomatiki.Repositories;

import diplomatiki.entity.ThesisGrade;
import diplomatiki.entity.Professor;
import diplomatiki.entity.Thesis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ThesisGradeRepository extends JpaRepository<ThesisGrade, Integer> {

    // Τελευταίος βαθμός από συγκεκριμένο καθηγητή για μια διπλωματική
    ThesisGrade findTopByThesis_IdAndProfessor_IdOrderBySubmittedAtDesc(Integer thesisId, Integer professorId);

    // Όλοι οι βαθμοί μιας διπλωματικής (ascending με βάση submittedAt)
    List<ThesisGrade> findByThesisOrderBySubmittedAtAsc(Thesis thesis);

    // Βαθμός συγκεκριμένου καθηγητή για συγκεκριμένη διπλωματική
    Optional<ThesisGrade> findByThesisAndProfessor(Thesis thesis, Professor professor);
}
