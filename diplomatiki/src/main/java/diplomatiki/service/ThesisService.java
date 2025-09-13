package diplomatiki.service;

import diplomatiki.Repositories.ProfessorRepository;
import diplomatiki.Repositories.ThesisGradeRepository;
import diplomatiki.Repositories.ThesisNoteRepository;
import diplomatiki.Repositories.ThesisRepository;
import diplomatiki.Repositories.UserRepository;
import diplomatiki.entity.Professor;
import diplomatiki.entity.Thesis;
import diplomatiki.entity.ThesisGrade;
import diplomatiki.entity.ThesisNote;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class ThesisService {

    private final ThesisRepository thesisRepository;
    private final ThesisNoteRepository thesisNoteRepository;
    private final ThesisGradeRepository thesisGradeRepository;
    private final ProfessorRepository professorRepository;
    private final UserRepository userRepository;

    public ThesisService(ThesisRepository thesisRepository,
                         ThesisNoteRepository thesisNoteRepository,
                         ThesisGradeRepository thesisGradeRepository,
                         ProfessorRepository professorRepository,
                         UserRepository userRepository) {
        this.thesisRepository = thesisRepository;
        this.thesisNoteRepository = thesisNoteRepository;
        this.thesisGradeRepository = thesisGradeRepository;
        this.professorRepository = professorRepository;
        this.userRepository = userRepository;
    }

    public List<Thesis> getThesesForProfessor(Professor professor) {
        return thesisRepository.findByTopic_Professor(professor);
    }

    public Optional<Professor> getProfessorFromPrincipal(Principal principal) {
        if (principal == null || principal.getName() == null) return Optional.empty();
        return userRepository.findByUsername(principal.getName())
                .flatMap(professorRepository::findByUser);
    }

    @Transactional
    public void saveNote(Integer thesisId, Integer professorId, String noteText) {
        Thesis thesis = thesisRepository.findById(thesisId)
                .orElseThrow(() -> new RuntimeException("Thesis not found"));

        Professor professor = professorRepository.findById(professorId)
                .orElseThrow(() -> new RuntimeException("Professor not found"));

        // Προληπτική κανονικοποίηση: trim & κόψιμο στα 300 chars (όριο στη ΒΔ)
        String normalizedText = noteText == null ? "" : noteText.trim();
        if (normalizedText.length() > 300) {
            normalizedText = normalizedText.substring(0, 300);
        }
        if (normalizedText.isEmpty()) {
            throw new IllegalArgumentException("Το κείμενο της σημείωσης δεν μπορεί να είναι κενό");
        }

        ThesisNote note = new ThesisNote();
        note.setThesis(thesis);
        note.setProfessor(professor);
        note.setNoteText(normalizedText);
        note.setCreatedAt(LocalDate.now()); // DATE column

        thesisNoteRepository.save(note);
    }

    @Transactional
    public void cancelAssignment(Integer thesisId, String reason) {
        Thesis thesis = thesisRepository.findById(thesisId)
                .orElseThrow(() -> new RuntimeException("Thesis not found"));

        // Κανονικοποιημένο status + ενημέρωση πεδίων ακύρωσης (από τη merged Thesis)
        thesis.setStatus("canceled");
        thesis.setCancelReason(reason);
        thesis.setCancellationDate(LocalDate.now());

        // Προαιρετικά θα μπορούσες να καθαρίσεις completion/grade αν είχαν οριστεί
        // thesis.setCompletionDate(null);
        // thesis.setGrade(null);

        thesisRepository.save(thesis);
    }

    @Transactional
    public void submitGrade(Integer thesisId, Integer professorId, Double grade, String details) {
        Thesis thesis = thesisRepository.findById(thesisId)
                .orElseThrow(() -> new RuntimeException("Thesis not found"));

        Professor professor = professorRepository.findById(professorId)
                .orElseThrow(() -> new RuntimeException("Professor not found"));

        if (grade == null || grade < 0.0 || grade > 10.0) {
            throw new IllegalArgumentException("Ο βαθμός πρέπει να είναι μεταξύ 0 και 10");
        }

        BigDecimal roundedGrade = BigDecimal.valueOf(grade).setScale(2, RoundingMode.HALF_UP);

        ThesisGrade gradeEntry = new ThesisGrade();
        gradeEntry.setThesis(thesis);
        gradeEntry.setProfessor(professor);
        gradeEntry.setOverallGrade(roundedGrade);
        gradeEntry.setDetails(details);
        gradeEntry.setSubmittedAt(LocalDate.now()); // DATE column

        thesisGradeRepository.save(gradeEntry);
    }
}
