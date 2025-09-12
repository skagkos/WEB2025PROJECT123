// src/main/java/diplomatiki/service/GrammateiaThesisService.java
package diplomatiki.service;

import diplomatiki.Repositories.*;
import diplomatiki.Controllers.GramateiaController;
import diplomatiki.entity.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class GrammateiaThesisService {

    private static final String STATUS_ACTIVE = "Ενεργή";
    private static final String STATUS_UNDER_EXAM = "Υπό Εξέταση";
    private static final String STATUS_COMPLETED = "Περατωμένη";
    private static final String STATUS_CANCELED = "Ακυρωμένη";

    private final ThesisRepository thesisRepo;
    private final StudentRepository studentRepo;
    private final ThesisTopicRepository topicRepo;
    private final ProfessorRepository professorRepo;
    private final CommitteeMemberRepository committeeRepo;

    public GrammateiaThesisService(ThesisRepository thesisRepo,
                                   StudentRepository studentRepo,
                                   ThesisTopicRepository topicRepo,
                                   ProfessorRepository professorRepo,
                                   CommitteeMemberRepository committeeRepo) {
        this.thesisRepo = thesisRepo;
        this.studentRepo = studentRepo;
        this.topicRepo = topicRepo;
        this.professorRepo = professorRepo;
        this.committeeRepo = committeeRepo;
    }

    // ===== Προβολή λίστας & λεπτομερειών =====

    /** Φέρνει όλες τις ΔΕ για τα δοσμένα statuses, ταξινομημένες ανά ημερομηνία ανάθεσης (desc). */
    @Transactional(readOnly = true)
    public List<Thesis> fetchThesesByStatuses(List<String> statuses) {
        return thesisRepo.findByStatusInOrderByAssignmentDateDesc(statuses);
    }

    /** Map<thesisId, "Ονομα1, Ονομα2, ..."> με τα ονόματα της επιτροπής. */
    @Transactional(readOnly = true)
    public Map<Integer, String> committeeNamesFor(List<Thesis> theses) {
        Map<Integer, String> map = new HashMap<>();
        for (Thesis t : theses) {
            String names = committeeRepo.findByThesis(t).stream()
                    .map(cm -> cm.getProfessor() != null ? cm.getProfessor().getFullName() : null)
                    .filter(Objects::nonNull)
                    .collect(Collectors.joining(", "));
            map.put(t.getId(), names.isBlank() ? "—" : names);
        }
        return map;
    }

    /** Map<thesisId, days> για «ημέρες από ανάθεση». */
    @Transactional(readOnly = true)
    public Map<Integer, Long> daysSinceAssignmentFor(List<Thesis> theses) {
        Map<Integer, Long> map = new HashMap<>();
        for (Thesis t : theses) {
            Long days = (t.getAssignmentDate() != null)
                    ? ChronoUnit.DAYS.between(t.getAssignmentDate(), LocalDate.now())
                    : null;
            map.put(t.getId(), days);
        }
        return map;
    }

    @Transactional(readOnly = true)
    public Thesis getThesisOrThrow(Integer id) {
        return thesisRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Δεν βρέθηκε ΔΕ με id=" + id));
    }

    @Transactional(readOnly = true)
    public List<String> committeeNamesList(Thesis thesis) {
        return committeeRepo.findByThesisOrderByInvitationDateAsc(thesis).stream()
                .map(cm -> cm.getProfessor() != null ? cm.getProfessor().getFullName() : null)
                .filter(StringUtils::hasText)
                .toList();
    }

    @Transactional(readOnly = true)
    public Long daysSinceAssignment(Thesis thesis) {
        return thesis.getAssignmentDate() == null ? null
                : ChronoUnit.DAYS.between(thesis.getAssignmentDate(), LocalDate.now());
    }

    // ===== Δημιουργία/Ενημέρωση ΔΕ + Επιτροπή =====

    @Transactional
    public Thesis createOrUpdateThesisWithCommittee(ThesisForm form) {
        Thesis thesis = findExisting(form).orElseGet(() -> {
            Thesis t = new Thesis();
            t.setStudent(requireStudent(form.getStudentId()));
            t.setTopic(requireTopic(form.getTopicId()));
            t.setStatus(StringUtils.hasText(form.getStatus()) ? form.getStatus() : STATUS_ACTIVE);
            t.setAssignmentDate(LocalDate.now());
            return t;
        });

        if (StringUtils.hasText(form.getStatus())) thesis.setStatus(form.getStatus());

        if (form.getTopicId() != null &&
                (thesis.getTopic() == null || !form.getTopicId().equals(thesis.getTopic().getId()))) {
            thesis.setTopic(requireTopic(form.getTopicId()));
        }

        if (form.getMemberIds() != null) {
            committeeRepo.deleteByThesis(thesis);
            List<Professor> members = professorRepo.findAllById(form.getMemberIds());
            for (Professor p : members) {
                CommitteeMember cm = new CommitteeMember();
                cm.setThesis(thesis);
                cm.setProfessor(p);
                cm.setRole(CommitteeMember.Role.member);
                committeeRepo.save(cm);
            }
        }

        return thesisRepo.save(thesis);
    }

    @Transactional
    public Thesis createThesisWithCommittee(ThesisForm form) {
        return createOrUpdateThesisWithCommittee(form);
    }

    // ===== Ενέργειες Γραμματείας (με ThesisForm) =====

    /** Καταχώρηση ΑΠ ΓΣ (π.χ. "123/2025") σε gsProtocolNumber / gsProtocolYear. */
    @Transactional
    public void saveApForThesis(ThesisForm form) {
        Thesis thesis = findOrCreateActive(form);
        applyApGs(thesis, form.getApGs());
        if (!StringUtils.hasText(thesis.getStatus())) thesis.setStatus(STATUS_ACTIVE);
        thesisRepo.save(thesis);
    }

    /** Ακύρωση ανάθεσης: αποθήκευση ΓΣ ακύρωσης, λόγου ακύρωσης, ημερομηνίας και αλλαγή status. */
    @Transactional
    public void cancelThesis(ThesisForm form) {
        Thesis thesis = findOrCreateActive(form);
        if (form.getCancelGsNumber() != null) thesis.setCancelGsNumber(form.getCancelGsNumber());
        if (form.getCancelGsYear() != null) thesis.setCancelGsYear(form.getCancelGsYear());
        if (StringUtils.hasText(form.getCancelReason())) thesis.setCancelReason(form.getCancelReason());
        thesis.setCancellationDate(LocalDate.now());
        thesis.setStatus(STATUS_CANCELED);
        thesisRepo.save(thesis);
    }

    /** Περάτωση: καταχώρηση βαθμού, link Νημερτή, ημερομηνίας περάτωσης & status. */
    @Transactional
    public void completeThesis(ThesisForm form) {
        Thesis thesis = findExisting(form)
                .orElseThrow(() -> new IllegalArgumentException("Δεν βρέθηκε διπλωματική για τον φοιτητή/θέμα."));

        if (form.getGrade() == null) throw new IllegalArgumentException("Λείπει βαθμός.");
        BigDecimal grade = form.getGrade().setScale(2, RoundingMode.HALF_UP);
        thesis.setGrade(grade);

        if (!StringUtils.hasText(form.getNemertesUrl()))
            throw new IllegalArgumentException("Λείπει σύνδεσμος Νημερτή.");
        thesis.setRepositoryLink(form.getNemertesUrl());

        thesis.setCompletionDate(LocalDate.now());
        thesis.setStatus(STATUS_COMPLETED);
        thesisRepo.save(thesis);
    }

    // ===== ΝΕΕΣ Ενέργειες (με ID) για χρήση από τον controller =====

    /** Καταχώρηση ΑΠ ΓΣ με βάση thesisId. */
    @Transactional
    public void saveApForThesisId(Integer thesisId, String apGs) {
        Thesis thesis = getThesisOrThrow(thesisId);
        applyApGs(thesis, apGs);
        if (!StringUtils.hasText(thesis.getStatus())) thesis.setStatus(STATUS_ACTIVE);
        thesisRepo.save(thesis);
    }

    /** Ακύρωση ανάθεσης με βάση thesisId. */
    @Transactional
    public void cancelThesisById(Integer thesisId, Integer cancelGsNumber, Integer cancelGsYear, String cancelReason) {
        Thesis thesis = getThesisOrThrow(thesisId);
        thesis.setCancelGsNumber(cancelGsNumber);
        thesis.setCancelGsYear(cancelGsYear);
        thesis.setCancelReason(StringUtils.hasText(cancelReason) ? cancelReason : "κατόπιν αίτησης φοιτητή/τριας");
        thesis.setCancellationDate(LocalDate.now());
        thesis.setStatus(STATUS_CANCELED);
        thesisRepo.save(thesis);
    }

    /** Ολοκλήρωση (βαθμός + Νημερτής) με βάση thesisId. */
    @Transactional
    public void completeThesisById(Integer thesisId, BigDecimal grade, String nemertesUrl) {
        Thesis thesis = getThesisOrThrow(thesisId);

        if (grade == null) throw new IllegalArgumentException("Λείπει βαθμός.");
        thesis.setGrade(grade.setScale(2, RoundingMode.HALF_UP));

        if (!StringUtils.hasText(nemertesUrl))
            throw new IllegalArgumentException("Λείπει σύνδεσμος Νημερτή.");
        thesis.setRepositoryLink(nemertesUrl);

        thesis.setCompletionDate(LocalDate.now());
        thesis.setStatus(STATUS_COMPLETED);
        thesisRepo.save(thesis);
    }

    // ===== IMPORT από JSON (update-only) =====

    @Transactional
    public int importStudents(List<GramateiaController.StudentImportDTO> items) {
        if (items == null) return 0;
        int updated = 0;

        for (GramateiaController.StudentImportDTO s : items) {
            Student entity = null;
            if (StringUtils.hasText(s.getAm())) {
                entity = studentRepo.findByAm(s.getAm()).orElse(null);
            }
            if (entity == null && StringUtils.hasText(s.getFirstName()) && StringUtils.hasText(s.getLastName())) {
                String fullName = (s.getFirstName().trim() + " " + s.getLastName().trim()).trim();
                entity = studentRepo.findByFullNameIgnoreCase(fullName).orElse(null);
            }
            if (entity == null) continue;

            if (StringUtils.hasText(s.getAm())) entity.setAm(s.getAm().trim());
            String fullName = ((s.getFirstName() == null ? "" : s.getFirstName().trim()) + " " +
                    (s.getLastName() == null ? "" : s.getLastName().trim())).trim();
            if (!fullName.isBlank()) entity.setFullName(fullName);
            if (StringUtils.hasText(s.getPhone())) entity.setPhoneMobile(s.getPhone().trim());

            studentRepo.save(entity);
            updated++;
        }
        return updated;
    }

    @Transactional
    public int importProfessors(List<GramateiaController.ProfessorImportDTO> items) {
        if (items == null) return 0;
        int updated = 0;

        for (GramateiaController.ProfessorImportDTO p : items) {
            String fullName = (
                    (p.getTitle() == null ? "" : p.getTitle().trim() + " ") +
                            (p.getFirstName() == null ? "" : p.getFirstName().trim() + " ") +
                            (p.getLastName() == null ? "" : p.getLastName().trim())
            ).trim();

            if (!StringUtils.hasText(fullName)) continue;

            Professor entity = professorRepo.findByFullNameIgnoreCase(fullName).orElse(null);
            if (entity == null) continue;

            entity.setFullName(fullName);
            professorRepo.save(entity);
            updated++;
        }
        return updated;
    }

    // ===== helpers =====

    private void applyApGs(Thesis thesis, String apGs) {
        if (!StringUtils.hasText(apGs)) return;
        String ap = apGs.trim();
        String number = ap;
        Integer year = null;
        int slash = ap.indexOf('/');
        if (slash > -1) {
            number = ap.substring(0, slash).trim();
            try {
                year = Integer.valueOf(ap.substring(slash + 1).trim());
            } catch (NumberFormatException ignored) {}
        }
        thesis.setGsProtocolNumber(number);
        if (year != null) thesis.setGsProtocolYear(year);
    }

    private Thesis findOrCreateActive(ThesisForm form) {
        return findExisting(form).orElseGet(() -> {
            Thesis t = new Thesis();
            t.setStudent(requireStudent(form.getStudentId()));
            t.setTopic(requireTopic(form.getTopicId()));
            t.setStatus(STATUS_ACTIVE);
            t.setAssignmentDate(LocalDate.now());
            return thesisRepo.save(t);
        });
    }

    private Optional<Thesis> findExisting(ThesisForm form) {
        if (form.getStudentId() != null && form.getTopicId() != null) {
            return thesisRepo.findByStudent_IdAndTopic_Id(form.getStudentId(), form.getTopicId());
        }
        if (form.getStudentId() != null) {
            return thesisRepo.findFirstByStudent_IdOrderByIdDesc(form.getStudentId());
        }
        return Optional.empty();
    }

    private Student requireStudent(Integer id) {
        return studentRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Δεν βρέθηκε φοιτητής"));
    }

    private ThesisTopic requireTopic(Integer id) {
        return topicRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Δεν βρέθηκε θέμα"));
    }
}
