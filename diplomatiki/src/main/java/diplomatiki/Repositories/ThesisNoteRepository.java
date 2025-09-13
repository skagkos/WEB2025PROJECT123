package diplomatiki.Repositories;

import diplomatiki.entity.ThesisNote;
import diplomatiki.entity.Professor;
import diplomatiki.entity.Thesis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ThesisNoteRepository extends JpaRepository<ThesisNote, Integer> {

    // Σημειώσεις συγκεκριμένου καθηγητή για συγκεκριμένη διπλωματική (φθίνουσα σειρά ημερομηνίας)
    List<ThesisNote> findByThesisAndProfessorOrderByCreatedAtDesc(Thesis thesis, Professor professor);

    // Εδώ μπορείς να προσθέσεις και άλλα custom queries αν χρειαστεί
}
