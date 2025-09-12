package diplomatiki.Repositories;

import diplomatiki.entity.ThesisNote;
import diplomatiki.entity.Professor;
import diplomatiki.entity.Thesis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ThesisNoteRepository extends JpaRepository<ThesisNote, Integer> {
    List<ThesisNote> findByThesisAndProfessorOrderByCreatedAtDesc(Thesis thesis, Professor professor);
}
