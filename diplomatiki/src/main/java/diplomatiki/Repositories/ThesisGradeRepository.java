package diplomatiki.Repositories;

import diplomatiki.entity.ThesisGrade;
import diplomatiki.entity.Professor;
import diplomatiki.entity.Thesis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ThesisGradeRepository extends JpaRepository<ThesisGrade, Integer> {
    List<ThesisGrade> findByThesisOrderBySubmittedAtAsc(Thesis thesis);
    Optional<ThesisGrade> findByThesisAndProfessor(Thesis thesis, Professor professor);
}
