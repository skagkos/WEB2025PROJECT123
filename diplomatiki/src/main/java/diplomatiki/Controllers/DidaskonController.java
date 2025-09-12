// src/main/java/diplomatiki/Controllers/DidaskonController.java
package diplomatiki.Controllers;

import diplomatiki.Repositories.*;
import diplomatiki.entity.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.Principal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/didaskon")
public class DidaskonController {

    private final ThesisTopicRepository topicRepo;
    private final ProfessorRepository professorRepo;
    private final UserRepository userRepository;
    private final StudentRepository studentRepo;
    private final ThesisRepository thesisRepo;
    private final CommitteeMemberRepository committeeRepo;

    private final ThesisNoteRepository noteRepo;
    private final ThesisGradeRepository gradeRepo;
    private final ThesisDraftRepository draftRepo;
    private final ThesisPresentationRepository presentationRepo;
    private final PublicAnnouncementRepository announcementRepo;

    private final Path uploadBase;

    public DidaskonController(ThesisTopicRepository topicRepo,
                              ProfessorRepository professorRepo,
                              UserRepository userRepository,
                              StudentRepository studentRepo,
                              ThesisRepository thesisRepo,
                              CommitteeMemberRepository committeeRepo,
                              ThesisNoteRepository noteRepo,
                              ThesisGradeRepository gradeRepo,
                              ThesisDraftRepository draftRepo,
                              ThesisPresentationRepository presentationRepo,
                              PublicAnnouncementRepository announcementRepo,
                              @Value("${upload.dir:/tmp/uploads}") String uploadDir) throws IOException {
        this.topicRepo = topicRepo;
        this.professorRepo = professorRepo;
        this.userRepository = userRepository;
        this.studentRepo = studentRepo;
        this.thesisRepo = thesisRepo;
        this.committeeRepo = committeeRepo;
        this.noteRepo = noteRepo;
        this.gradeRepo = gradeRepo;
        this.draftRepo = draftRepo;
        this.presentationRepo = presentationRepo;
        this.announcementRepo = announcementRepo;

        this.uploadBase = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(this.uploadBase);
    }

    // ----------------- Helpers -----------------
    private Optional<Professor> getProfessorForPrincipal(Principal principal) {
        if (principal == null || principal.getName() == null) return Optional.empty();
        return userRepository.findByUsername(principal.getName()).flatMap(professorRepo::findByUser);
    }

    private boolean isSupervisor(Thesis t, Professor me) {
        return t.getTopic() != null && t.getTopic().getProfessor() != null
                && Objects.equals(t.getTopic().getProfessor().getId(), me.getId());
    }

    private boolean isAcceptedMember(Thesis t, Professor me) {
        return committeeRepo.findByThesis(t).stream()
                .anyMatch(cm -> cm.getProfessor() != null
                        && cm.getProfessor().getId() != null
                        && Objects.equals(cm.getProfessor().getId(), me.getId())
                        && Boolean.TRUE.equals(cm.getAccepted()));
    }

    private boolean iAmInvolved(Thesis t, Professor me) {
        return isSupervisor(t, me) || isAcceptedMember(t, me);
    }

    // Όλες οι διπλωματικές που με αφορούν (ως επιβλέπων ή αποδεκτό μέλος)
    private List<Thesis> myInvolvedTheses(Professor me) {
        List<Thesis> asSupervisor = thesisRepo.findByTopic_Professor(me);
        Set<Integer> ids = asSupervisor.stream()
                .map(Thesis::getId).filter(Objects::nonNull).collect(Collectors.toSet());

        List<Integer> memberIds = committeeRepo.distinctThesisIdsWhereProfessorAccepted(me);
        for (Integer tid : memberIds) {
            thesisRepo.findById(tid).ifPresent(t -> {
                if (t.getId() != null && !ids.contains(t.getId())) {
                    asSupervisor.add(t);
                    ids.add(t.getId());
                }
            });
        }

        return asSupervisor.stream()
                .sorted(Comparator.comparing(Thesis::getAssignmentDate,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
    }

    // ----------------- Home -----------------
    @GetMapping
    public String didaskonHome() {
        return "didaskon/didaskon";
    }

    // ----------------- ΘΕΜΑΤΑ -----------------
    @GetMapping("/themata")
    public String showThemata(Model model, Principal principal) {
        Optional<Professor> profOpt = getProfessorForPrincipal(principal);
        if (profOpt.isEmpty()) return "redirect:/login";
        model.addAttribute("topics", topicRepo.findByProfessor(profOpt.get()));
        return "didaskon/themata";
    }

    @PostMapping("/themata")
    public String createThema(@RequestParam String title,
                              @RequestParam String summary,
                              @RequestParam("pdf") MultipartFile pdfFile,
                              Model model,
                              Principal principal) {
        Optional<Professor> professorOpt = getProfessorForPrincipal(principal);
        if (professorOpt.isEmpty()) return "redirect:/login";

        if (title == null || title.isBlank()) {
            model.addAttribute("error", "❌ Ο τίτλος είναι υποχρεωτικός.");
            return showThemata(model, principal);
        }
        if (summary == null || summary.isBlank()) {
            model.addAttribute("error", "❌ Η σύνοψη είναι υποχρεωτική.");
            return showThemata(model, principal);
        }
        if (pdfFile == null || pdfFile.isEmpty()) {
            model.addAttribute("error", "❌ Το PDF είναι υποχρεωτικό.");
            return showThemata(model, principal);
        }

        String originalFilename = StringUtils.cleanPath(
                Optional.ofNullable(pdfFile.getOriginalFilename()).orElse(""));
        if (originalFilename.isBlank() || originalFilename.contains("..")) {
            model.addAttribute("error", "❌ Άκυρο όνομα αρχείου.");
            return showThemata(model, principal);
        }

        try {
            String fileName = UUID.randomUUID() + "_" + originalFilename;
            Path target = uploadBase.resolve(fileName);
            Files.copy(pdfFile.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

            ThesisTopic topic = new ThesisTopic();
            topic.setTitle(title);
            topic.setSummary(summary);
            topic.setDescriptionPdfPath("/pdfs/" + fileName);
            topic.setAssigned(false);
            topic.setProfessor(professorOpt.get());

            topicRepo.save(topic);
            return "redirect:/didaskon/themata?created";
        } catch (IOException e) {
            model.addAttribute("error", "❌ Σφάλμα κατά την αποθήκευση αρχείου.");
            return showThemata(model, principal);
        }
    }

    @GetMapping("/themata/edit/{id}")
    public String showEditForm(@PathVariable Integer id, Model model, Principal principal) {
        Optional<ThesisTopic> topicOpt = topicRepo.findById(id);
        if (topicOpt.isEmpty()) return "redirect:/didaskon/themata";
        ThesisTopic topic = topicOpt.get();

        Optional<Professor> profOpt = getProfessorForPrincipal(principal);
        if (profOpt.isEmpty() || topic.getProfessor() == null ||
                !Objects.equals(profOpt.get().getId(), topic.getProfessor().getId())) {
            return "redirect:/didaskon/themata";
        }
        model.addAttribute("topic", topic);
        return "didaskon/edit_thematos";
    }

    @PostMapping("/themata/edit/{id}")
    public String updateThema(@PathVariable Integer id,
                              @RequestParam String title,
                              @RequestParam String summary,
                              @RequestParam(value = "pdf", required = false) MultipartFile pdfFile,
                              Principal principal,
                              Model model) {
        Optional<Professor> profOpt = getProfessorForPrincipal(principal);
        if (profOpt.isEmpty()) return "redirect:/login";

        Optional<ThesisTopic> existingOpt = topicRepo.findById(id);
        if (existingOpt.isEmpty()) return "redirect:/didaskon/themata";
        ThesisTopic existing = existingOpt.get();

        if (existing.getProfessor() == null ||
                !Objects.equals(profOpt.get().getId(), existing.getProfessor().getId())) {
            return "redirect:/didaskon/themata";
        }

        if (title == null || title.isBlank()) {
            model.addAttribute("topic", existing);
            model.addAttribute("error", "❌ Ο τίτλος είναι υποχρεωτικός.");
            return "didaskon/edit_thematos";
        }
        if (summary == null || summary.isBlank()) {
            model.addAttribute("topic", existing);
            model.addAttribute("error", "❌ Η σύνοψη είναι υποχρεωτική.");
            return "didaskon/edit_thematos";
        }

        existing.setTitle(title);
        existing.setSummary(summary);

        if (pdfFile != null && !pdfFile.isEmpty()) {
            String originalFilename = StringUtils.cleanPath(
                    Optional.ofNullable(pdfFile.getOriginalFilename()).orElse(""));
            if (!originalFilename.isBlank() && !originalFilename.contains("..")) {
                try {
                    String fileName = UUID.randomUUID() + "_" + originalFilename;
                    Path target = uploadBase.resolve(fileName);
                    Files.copy(pdfFile.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
                    existing.setDescriptionPdfPath("/pdfs/" + fileName);
                } catch (IOException e) {
                    model.addAttribute("topic", existing);
                    model.addAttribute("error", "❌ Σφάλμα κατά το ανέβασμα νέου PDF.");
                    return "didaskon/edit_thematos";
                }
            }
        }

        topicRepo.save(existing);
        return "redirect:/didaskon/themata?updated";
    }

    // ----------------- ΑΝΑΘΕΣΗ -----------------
    @GetMapping("/anathesi")
    public String showAssignmentPage(Model model, Principal principal) {
        model.addAttribute("pendingAssignments", thesisRepo.findByStatus("pending"));
        return "didaskon/anathesi";
    }

    @PostMapping("/anathesi")
    public String assignThesis(@RequestParam("studentId") Integer studentId,
                               @RequestParam("topicId") Integer topicId,
                               Principal principal) {

        Optional<Professor> profOpt = getProfessorForPrincipal(principal);
        if (profOpt.isEmpty()) return "redirect:/login";

        Optional<Student> studentOpt = studentRepo.findById(studentId);
        Optional<ThesisTopic> topicOpt = topicRepo.findById(topicId);

        if (studentOpt.isEmpty() || topicOpt.isEmpty()) {
            return "redirect:/didaskon/anathesi?error=missing";
        }

        ThesisTopic topic = topicOpt.get();
        if (topic.getProfessor() == null ||
                !Objects.equals(topic.getProfessor().getId(), profOpt.get().getId()) ||
                Boolean.TRUE.equals(topic.getAssigned())) {
            return "redirect:/didaskon/anathesi?error=forbidden";
        }

        Thesis thesis = new Thesis();
        thesis.setStudent(studentOpt.get());
        thesis.setTopic(topic);
        thesis.setStatus("pending");
        thesis.setAssignmentDate(LocalDate.now());
        thesisRepo.save(thesis);

        topic.setAssigned(true);
        topicRepo.save(topic);

        return "redirect:/didaskon/anathesi?success";
    }

    @PostMapping("/anathesi/delete")
    public String cancelAssignment(@RequestParam("thesisId") Integer thesisId) {
        thesisRepo.findById(thesisId).ifPresent(thesis -> {
            ThesisTopic topic = thesis.getTopic();
            if (topic != null) {
                topic.setAssigned(false);
                topicRepo.save(topic);
            }
            thesisRepo.delete(thesis);
        });
        return "redirect:/didaskon/anathesi";
    }

    // ----------------- JSON για δυναμικά dropdowns -----------------
    @GetMapping("/api/anathesi/students")
    @ResponseBody
    public List<Map<String, Object>> searchStudents(@RequestParam("q") String q) {
        String needle = Optional.ofNullable(q).orElse("").trim();
        if (needle.isEmpty()) return Collections.emptyList();

        List<Student> matches = studentRepo
                .findTop10ByAmContainingIgnoreCaseOrFullNameContainingIgnoreCase(needle, needle);

        List<Map<String, Object>> out = new ArrayList<>();
        for (Student s : matches) {
            Map<String, Object> row = new HashMap<>();
            row.put("id", s.getId());
            row.put("am", s.getAm());
            row.put("fullName", s.getFullName());
            out.add(row);
        }
        return out;
    }

    @GetMapping("/api/anathesi/topics")
    @ResponseBody
    public List<Map<String, Object>> availableTopicsForLoggedProfessor(Principal principal) {
        Optional<Professor> profOpt = getProfessorForPrincipal(principal);
        if (profOpt.isEmpty()) return Collections.emptyList();

        List<ThesisTopic> topics = topicRepo.findByProfessor_IdAndAssignedFalse(profOpt.get().getId());

        List<Map<String, Object>> out = new ArrayList<>();
        for (ThesisTopic t : topics) {
            Map<String, Object> row = new HashMap<>();
            row.put("id", t.getId());
            row.put("title", t.getTitle());
            out.add(row);
        }
        return out;
    }

    // ----------------- ΠΡΟΣΚΛΗΣΕΙΣ -----------------
    @GetMapping("/proskliseis")
    public String viewInvitationsAndForm(Model model, Principal principal) {
        Optional<Professor> meOpt = getProfessorForPrincipal(principal);
        if (meOpt.isEmpty()) return "redirect:/login";
        Professor me = meOpt.get();

        model.addAttribute("theses", thesisRepo.findByTopic_Professor(me));
        model.addAttribute("professors", professorRepo.findAll());
        model.addAttribute("myProfessorId", me.getId());

        model.addAttribute("incomingInvites",
                committeeRepo.findByProfessorAndAcceptedIsNullOrderByInvitationDateDesc(me));
        model.addAttribute("outgoingInvites",
                committeeRepo.findByThesis_Topic_ProfessorAndAcceptedIsNullOrderByInvitationDateDesc(me));

        return "didaskon/proskliseis";
    }

    @PostMapping("/proskliseis")
    public String submitInvitation(@RequestParam("thesisId") Integer thesisId,
                                   @RequestParam("professorId") Integer professorId,
                                   @RequestParam("role") String role,
                                   Principal principal) {

        Optional<Professor> meOpt = getProfessorForPrincipal(principal);
        if (meOpt.isEmpty()) return "redirect:/login";
        Professor me = meOpt.get();

        Optional<Thesis> thesisOpt = thesisRepo.findById(thesisId);
        Optional<Professor> profOpt = professorRepo.findById(professorId);
        if (thesisOpt.isEmpty() || profOpt.isEmpty()) {
            return "redirect:/didaskon/proskliseis?error=missing";
        }

        Thesis thesis = thesisOpt.get();
        Professor targetProfessor = profOpt.get();

        if (thesis.getTopic() == null || thesis.getTopic().getProfessor() == null ||
                !Objects.equals(thesis.getTopic().getProfessor().getId(), me.getId())) {
            return "redirect:/didaskon/proskliseis?error=forbidden";
        }

        if (Objects.equals(targetProfessor.getId(), me.getId())) {
            return "redirect:/didaskon/proskliseis?error=selfInvite";
        }

        boolean alreadyInvited = committeeRepo.findByThesis(thesis).stream()
                .anyMatch(cm -> cm.getProfessor() != null
                        && cm.getProfessor().getId() != null
                        && Objects.equals(cm.getProfessor().getId(), targetProfessor.getId())
                        && cm.getRole() != null
                        && cm.getRole().name().equalsIgnoreCase(role)
                        && cm.getAccepted() == null);

        if (alreadyInvited) {
            return "redirect:/didaskon/proskliseis?error=alreadyInvited";
        }

        CommitteeMember cm = new CommitteeMember();
        cm.setThesis(thesis);
        cm.setProfessor(targetProfessor);
        try {
            cm.setRole(CommitteeMember.Role.valueOf(role));
        } catch (IllegalArgumentException e) {
            return "redirect:/didaskon/proskliseis?error=invalidRole";
        }
        cm.setAccepted(null);
        cm.setInvitationDate(LocalDate.now());
        cm.setResponseDate(null);
        committeeRepo.save(cm);

        return "redirect:/didaskon/proskliseis?success";
    }

    @PostMapping("/proskliseis/accept")
    public String acceptInvitation(@RequestParam("committeeId") Integer id) {
        committeeRepo.findById(id).ifPresent(cm -> {
            cm.setAccepted(true);
            cm.setResponseDate(LocalDate.now());
            committeeRepo.save(cm);
        });
        return "redirect:/didaskon/proskliseis?accepted";
    }

    @PostMapping("/proskliseis/reject")
    public String rejectInvitation(@RequestParam("committeeId") Integer id) {
        committeeRepo.findById(id).ifPresent(cm -> {
            cm.setAccepted(false);
            cm.setResponseDate(LocalDate.now());
            committeeRepo.save(cm);
        });
        return "redirect:/didaskon/proskliseis?rejected";
    }

    // ----------------- ΛΙΣΤΑ & EXPORTS -----------------
    @GetMapping("/lista_diplwmatikon")
    public String listDiplomata(@RequestParam(value = "q", required = false) String q,
                                @RequestParam(value = "status", required = false) String status,
                                Model model,
                                Principal principal) {
        Optional<Professor> meOpt = getProfessorForPrincipal(principal);
        if (meOpt.isEmpty()) return "redirect:/login";
        Professor me = meOpt.get();

        List<Thesis> all = thesisRepo.findByTopic_Professor(me);

        String needle = q == null ? "" : q.trim().toLowerCase();
        String st = status == null ? "" : status.trim().toLowerCase();

        List<Thesis> filtered = all.stream()
                .filter(t -> st.isEmpty() || (t.getStatus() != null && t.getStatus().equalsIgnoreCase(st)))
                .filter(t -> {
                    if (needle.isEmpty()) return true;
                    String title = t.getTopic() != null ? String.valueOf(t.getTopic().getTitle()).toLowerCase() : "";
                    String sName = t.getStudent() != null ? String.valueOf(t.getStudent().getFullName()).toLowerCase() : "";
                    String sAm = t.getStudent() != null ? String.valueOf(t.getStudent().getAm()).toLowerCase() : "";
                    return title.contains(needle) || sName.contains(needle) || sAm.contains(needle);
                })
                .sorted(Comparator.comparing(Thesis::getAssignmentDate,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());

        model.addAttribute("theses", filtered);
        model.addAttribute("q", q);
        model.addAttribute("status", status);
        model.addAttribute("statuses", List.of("pending", "active", "under_review", "completed", "canceled"));

        return "didaskon/lista_diplwmatikon";
    }

    @GetMapping(value = "/lista_diplwmatikon/export.csv", produces = "text/csv; charset=UTF-8")
    @ResponseBody
    public ResponseEntity<byte[]> exportDiplomataCsv(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "status", required = false) String status,
            Principal principal) {

        Optional<Professor> meOpt = getProfessorForPrincipal(principal);
        if (meOpt.isEmpty()) return ResponseEntity.status(302).build();
        Professor me = meOpt.get();

        List<Thesis> all = thesisRepo.findByTopic_Professor(me);

        String needle = q == null ? "" : q.trim().toLowerCase();
        String st = status == null ? "" : status.trim().toLowerCase();

        List<Thesis> filtered = all.stream()
                .filter(t -> st.isEmpty() || (t.getStatus() != null && t.getStatus().equalsIgnoreCase(st)))
                .filter(t -> {
                    if (needle.isEmpty()) return true;
                    String title = t.getTopic() != null ? String.valueOf(t.getTopic().getTitle()).toLowerCase() : "";
                    String sName = t.getStudent() != null ? String.valueOf(t.getStudent().getFullName()).toLowerCase() : "";
                    String sAm = t.getStudent() != null ? String.valueOf(t.getStudent().getAm()).toLowerCase() : "";
                    return title.contains(needle) || sName.contains(needle) || sAm.contains(needle);
                })
                .sorted(Comparator.comparing(Thesis::getAssignmentDate,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());

        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append("ID;Θέμα;ΑΜ Φοιτητή;Ονοματεπώνυμο;Κατάσταση;Ημ/νία Ανάθεσης\n");
        for (Thesis t : filtered) {
            String id = String.valueOf(t.getId());
            String tit = t.getTopic() != null ? safeCsv(t.getTopic().getTitle()) : "";
            String am = t.getStudent() != null ? safeCsv(t.getStudent().getAm()) : "";
            String name = t.getStudent() != null ? safeCsv(t.getStudent().getFullName()) : "";
            String stv = t.getStatus() != null ? safeCsv(t.getStatus()) : "";
            String date = t.getAssignmentDate() != null ? t.getAssignmentDate().toString() : "";
            sb.append(String.join(";", List.of(id, tit, am, name, stv, date))).append('\n');
        }

        byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=theses.csv")
                .body(bytes);
    }

    @GetMapping(value = "/lista_diplwmatikon/export.json", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public List<Map<String, Object>> exportDiplomataJson(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "status", required = false) String status,
            Principal principal) {

        Optional<Professor> meOpt = getProfessorForPrincipal(principal);
        if (meOpt.isEmpty()) return List.of();
        Professor me = meOpt.get();

        List<Thesis> all = thesisRepo.findByTopic_Professor(me);

        String needle = q == null ? "" : q.trim().toLowerCase();
        String st = status == null ? "" : status.trim().toLowerCase();

        return all.stream()
                .filter(t -> st.isEmpty() || (t.getStatus() != null && t.getStatus().equalsIgnoreCase(st)))
                .filter(t -> {
                    if (needle.isEmpty()) return true;
                    String title = t.getTopic() != null ? String.valueOf(t.getTopic().getTitle()).toLowerCase() : "";
                    String sName = t.getStudent() != null ? String.valueOf(t.getStudent().getFullName()).toLowerCase() : "";
                    String sAm = t.getStudent() != null ? String.valueOf(t.getStudent().getAm()).toLowerCase() : "";
                    return title.contains(needle) || sName.contains(needle) || sAm.contains(needle);
                })
                .sorted(Comparator.comparing(Thesis::getAssignmentDate,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(t -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", t.getId());
                    m.put("topicTitle", t.getTopic() != null ? t.getTopic().getTitle() : null);
                    m.put("studentAm", t.getStudent() != null ? t.getStudent().getAm() : null);
                    m.put("studentName", t.getStudent() != null ? t.getStudent().getFullName() : null);
                    m.put("status", t.getStatus());
                    m.put("assignmentDate", t.getAssignmentDate());
                    return m;
                })
                .collect(Collectors.toList());
    }

    private String safeCsv(String s) {
        if (s == null) return "";
        return s.replace("\r", " ")
                .replace("\n", " ")
                .replace(";", ",");
    }

    // ----------------- ΔΙΑΧΕΙΡΙΣΗ ΔΙΠΛΩΜΑΤΙΚΗΣ -----------------

    @GetMapping("/diplwmatiki/{id}")
    public String thesisDetails(@PathVariable Integer id, Model model, Principal principal) {
        Optional<Professor> meOpt = getProfessorForPrincipal(principal);
        if (meOpt.isEmpty()) return "redirect:/login";
        Professor me = meOpt.get();

        Optional<Thesis> thOpt = thesisRepo.findById(id);
        if (thOpt.isEmpty()) return "redirect:/didaskon/lista_diplwmatikon";

        Thesis th = thOpt.get();
        if (!iAmInvolved(th, me)) {
            return "redirect:/didaskon/lista_diplwmatikon";
        }

        boolean amSupervisor = isSupervisor(th, me);
        boolean twoYearsPassed = th.getAssignmentDate() != null &&
                ChronoUnit.YEARS.between(th.getAssignmentDate(), LocalDate.now()) >= 2;

        model.addAttribute("thesis", th);

        List<CommitteeMember> committee = committeeRepo.findByThesis(th).stream()
                .sorted(Comparator.comparing(CommitteeMember::getInvitationDate,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList());
        model.addAttribute("committee", committee);

        model.addAttribute("amSupervisor", amSupervisor);
        model.addAttribute("twoYearsPassed", twoYearsPassed);
        model.addAttribute("iAmInvolved", iAmInvolved(th, me));

        model.addAttribute("myNotes", noteRepo.findByThesisAndProfessorOrderByCreatedAtDesc(th, me));

        draftRepo.findTop1ByThesisOrderByUploadDateDesc(th)
                .ifPresent(d -> model.addAttribute("latestDraft", d));

        presentationRepo.findByThesis(th)
                .ifPresent(p -> model.addAttribute("presentation", p));

        List<ThesisGrade> grades = gradeRepo.findByThesisOrderBySubmittedAtAsc(th);
        model.addAttribute("grades", grades);

        model.addAttribute("canCancelPending", amSupervisor && "pending".equalsIgnoreCase(th.getStatus()));
        model.addAttribute("canCancelActive", amSupervisor && "active".equalsIgnoreCase(th.getStatus()) && twoYearsPassed);
        model.addAttribute("canMoveToUnderReview", amSupervisor && "active".equalsIgnoreCase(th.getStatus()));
        model.addAttribute("isUnderReview", "under_review".equalsIgnoreCase(th.getStatus()));

        return "didaskon/diacheirisi";
    }

    // Υπό Ανάθεση: ακύρωση
    @PostMapping("/diplwmatiki/{id}/cancel-pending")
    public String cancelPending(@PathVariable Integer id, Principal principal) {
        Optional<Professor> meOpt = getProfessorForPrincipal(principal);
        if (meOpt.isEmpty()) return "redirect:/login";
        Professor me = meOpt.get();

        Optional<Thesis> opt = thesisRepo.findById(id);
        if (opt.isEmpty()) return "redirect:/didaskon/lista_diplwmatikon";
        Thesis th = opt.get();

        if (!isSupervisor(th, me) || !"pending".equalsIgnoreCase(th.getStatus())) {
            return "redirect:/didaskon/diplwmatiki/" + id + "?forbidden";
        }

        committeeRepo.findByThesis(th).forEach(cm -> committeeRepo.deleteById(cm.getId()));

        ThesisTopic topic = th.getTopic();
        thesisRepo.delete(th);
        if (topic != null) {
            topic.setAssigned(false);
            topicRepo.save(topic);
        }
        return "redirect:/didaskon/lista_diplwmatikon?pendingCanceled";
    }

    // Ενεργή: προσθήκη σημείωσης
    @PostMapping("/diplwmatiki/{id}/note")
    public String addNote(@PathVariable Integer id,
                          @RequestParam("text") String text,
                          Principal principal) {
        Optional<Professor> meOpt = getProfessorForPrincipal(principal);
        if (meOpt.isEmpty()) return "redirect:/login";
        Professor me = meOpt.get();

        Optional<Thesis> opt = thesisRepo.findById(id);
        if (opt.isEmpty()) return "redirect:/didaskon/lista_diplwmatikon";
        Thesis th = opt.get();

        if (!iAmInvolved(th, me)) return "redirect:/didaskon/diplwmatiki/" + id + "?forbidden";
        if (text == null) text = "";
        text = text.trim();
        if (text.isEmpty() || text.length() > 300) {
            return "redirect:/didaskon/diplwmatiki/" + id + "?noteError";
        }

        ThesisNote n = new ThesisNote();
        n.setThesis(th);
        n.setProfessor(me);
        n.setNoteText(text);
        n.setCreatedAt(LocalDate.now()); // ✅ DATE column
        noteRepo.save(n);

        return "redirect:/didaskon/diplwmatiki/" + id + "?noteAdded";
    }

    // Ενεργή: ακύρωση μετά από 2 έτη (μόνο επιβλέπων)
    @PostMapping("/diplwmatiki/{id}/cancel-active")
    public String cancelActive(@PathVariable Integer id,
                               @RequestParam("gsNumber") String gsNumber,
                               @RequestParam("gsYear") Integer gsYear,
                               Principal principal) {
        Optional<Professor> meOpt = getProfessorForPrincipal(principal);
        if (meOpt.isEmpty()) return "redirect:/login";
        Professor me = meOpt.get();

        Optional<Thesis> opt = thesisRepo.findById(id);
        if (opt.isEmpty()) return "redirect:/didaskon/lista_diplwmatikon";
        Thesis th = opt.get();

        boolean allowed = isSupervisor(th, me)
                && "active".equalsIgnoreCase(th.getStatus())
                && th.getAssignmentDate() != null
                && ChronoUnit.YEARS.between(th.getAssignmentDate(), LocalDate.now()) >= 2;

        if (!allowed) return "redirect:/didaskon/diplwmatiki/" + id + "?forbidden";

        th.setStatus("canceled");
        th.setGsProtocolNumber(gsNumber);
        th.setGsProtocolYear(gsYear);
        thesisRepo.save(th);

        return "redirect:/didaskon/diplwmatiki/" + id + "?activeCanceled";
    }

    // Ενεργή -> Υπό Εξέταση
    @PostMapping("/diplwmatiki/{id}/to-under-review")
    public String toUnderReview(@PathVariable Integer id, Principal principal) {
        Optional<Professor> meOpt = getProfessorForPrincipal(principal);
        if (meOpt.isEmpty()) return "redirect:/login";
        Professor me = meOpt.get();

        Optional<Thesis> opt = thesisRepo.findById(id);
        if (opt.isEmpty()) return "redirect:/didaskon/lista_diplwmatikon";
        Thesis th = opt.get();

        if (!isSupervisor(th, me) || !"active".equalsIgnoreCase(th.getStatus())) {
            return "redirect:/didaskon/diplwmatiki/" + id + "?forbidden";
        }
        th.setStatus("under_review");
        thesisRepo.save(th);
        return "redirect:/didaskon/diplwmatiki/" + id + "?movedUnderReview";
    }

    // Υπό Εξέταση: καταχώρηση βαθμού
    @PostMapping("/diplwmatiki/{id}/grade")
    public String submitGrade(@PathVariable Integer id,
                              @RequestParam("grade") BigDecimal grade,
                              @RequestParam(value = "details", required = false) String details,
                              Principal principal) {
        Optional<Professor> meOpt = getProfessorForPrincipal(principal);
        if (meOpt.isEmpty()) return "redirect:/login";
        Professor me = meOpt.get();

        Optional<Thesis> opt = thesisRepo.findById(id);
        if (opt.isEmpty()) return "redirect:/didaskon/lista_diplwmatikon";
        Thesis th = opt.get();

        if (!"under_review".equalsIgnoreCase(th.getStatus())) {
            return "redirect:/didaskon/diplwmatiki/" + id + "?gradingNotOpen";
        }
        if (!iAmInvolved(th, me)) {
            return "redirect:/didaskon/diplwmatiki/" + id + "?forbidden";
        }
        if (grade == null || grade.compareTo(new BigDecimal("0.00")) < 0 || grade.compareTo(new BigDecimal("10.00")) > 0) {
            return "redirect:/didaskon/diplwmatiki/" + id + "?invalidGrade";
        }

        ThesisGrade tg = gradeRepo.findByThesisAndProfessor(th, me).orElseGet(ThesisGrade::new);
        tg.setThesis(th);
        tg.setProfessor(me);
        tg.setOverallGrade(grade.setScale(2, java.math.RoundingMode.HALF_UP));
        tg.setDetails(details);
        tg.setSubmittedAt(LocalDate.now()); // ✅ DATE column
        gradeRepo.save(tg);

        return "redirect:/didaskon/diplwmatiki/" + id + "?gradeSaved";
    }

    // Υπό Εξέταση: παραγωγή ανακοίνωσης παρουσίασης
    @PostMapping("/diplwmatiki/{id}/announcement")
    public String generateAnnouncement(@PathVariable Integer id, Principal principal) {
        Optional<Professor> meOpt = getProfessorForPrincipal(principal);
        if (meOpt.isEmpty()) return "redirect:/login";
        Professor me = meOpt.get();

        Optional<Thesis> opt = thesisRepo.findById(id);
        if (opt.isEmpty()) return "redirect:/didaskon/lista_diplwmatikon";
        Thesis th = opt.get();

        if (!isSupervisor(th, me)) return "redirect:/didaskon/diplwmatiki/" + id + "?forbidden";

        Optional<ThesisPresentation> presOpt = presentationRepo.findByThesis(th);
        if (presOpt.isEmpty()) return "redirect:/didaskon/diplwmatiki/" + id + "?noPresentation";

        ThesisPresentation p = presOpt.get();
        String studentName = th.getStudent() != null ? th.getStudent().getFullName() : "";
        String topicTitle = th.getTopic() != null ? th.getTopic().getTitle() : "";
        String when = p.getPresentationDate() != null ? p.getPresentationDate().toString() : "";
        String where = p.getLocationOrLink() != null ? p.getLocationOrLink() : "";

        String text = """
                Ανακοίνωση Παρουσίασης Διπλωματικής Εργασίας

                Φοιτητής/τρια: %s
                Τίτλος: %s
                Ημερομηνία/Ώρα: %s
                Τόπος/Σύνδεσμος: %s
                """.formatted(studentName, topicTitle, when, where);

        p.setAnnouncementText(text);
        presentationRepo.save(p);

        PublicAnnouncement a = new PublicAnnouncement();
        a.setThesis(th);
        announcementRepo.save(a);

        return "redirect:/didaskon/diplwmatiki/" + id + "?announcementReady";
    }

    // ----------------- ΣΤΑΤΙΣΤΙΚΑ -----------------
    @GetMapping("/statistika")
    public String statistika(Model model, Principal principal) {
        Optional<Professor> meOpt = getProfessorForPrincipal(principal);
        if (meOpt.isEmpty()) return "redirect:/login";
        Professor me = meOpt.get();

        List<Thesis> supervised = thesisRepo.findByTopic_Professor(me);
        Set<Integer> supervisedIds = supervised.stream()
                .map(Thesis::getId).filter(Objects::nonNull).collect(Collectors.toSet());
        long totalSupervisor = supervised.size();

        List<Integer> acceptedIds = committeeRepo.distinctThesisIdsWhereProfessorAccepted(me);
        List<Integer> memberOnlyIds = acceptedIds.stream()
                .filter(id -> !supervisedIds.contains(id))
                .toList();
        long totalMember = memberOnlyIds.size();

        java.util.function.ToLongFunction<Thesis> monthsSpent = t -> {
            if (t.getAssignmentDate() == null) return 0L;
            LocalDate end = (t.getCompletionDate() != null) ? t.getCompletionDate() : LocalDate.now();
            return Math.max(0, ChronoUnit.MONTHS.between(t.getAssignmentDate(), end));
        };

        double avgMonthsSupervisor = supervised.stream()
                .filter(t -> t.getAssignmentDate() != null)
                .mapToLong(monthsSpent)
                .average().orElse(0.0);

        double avgMonthsMember = memberOnlyIds.stream()
                .map(thesisRepo::findById).filter(Optional::isPresent).map(Optional::get)
                .filter(t -> t.getAssignmentDate() != null)
                .mapToLong(monthsSpent)
                .average().orElse(0.0);

        double avgGradeSupervisor = supervised.stream()
                .map(Thesis::getGrade).filter(Objects::nonNull)
                .mapToDouble(BigDecimal::doubleValue)
                .average().orElse(0.0);

        double avgGradeMember = memberOnlyIds.stream()
                .map(thesisRepo::findById).filter(Optional::isPresent).map(Optional::get)
                .map(Thesis::getGrade).filter(Objects::nonNull)
                .mapToDouble(BigDecimal::doubleValue)
                .average().orElse(0.0);

        Map<String, Object> stats = new HashMap<>();
        stats.put("avgCompletionMonths", Map.of("supervisor", avgMonthsSupervisor, "member", avgMonthsMember));
        stats.put("avgGrade", Map.of("supervisor", avgGradeSupervisor, "member", avgGradeMember));
        stats.put("total", Map.of("supervisor", totalSupervisor, "member", totalMember));

        model.addAttribute("stats", stats);
        return "didaskon/statistika";
    }

    // alias: /didaskon/diacheirisi/{id}
    @GetMapping("/diacheirisi/{id}")
    public String diacheirisiAlias(@PathVariable Integer id, Model model, Principal principal) {
        return thesisDetails(id, model, principal);
    }

    // /didaskon/diacheirisi?id=123  — χωρίς id δείχνουμε selector (χωρίς NPE)
    @GetMapping("/diacheirisi")
    public String diacheirisiQuery(@RequestParam(value = "id", required = false) Integer id,
                                   Model model,
                                   Principal principal) {
        Optional<Professor> meOpt = getProfessorForPrincipal(principal);
        if (meOpt.isEmpty()) return "redirect:/login";
        Professor me = meOpt.get();

        if (id != null) {
            return thesisDetails(id, model, principal);
        }

        List<Thesis> myTheses = myInvolvedTheses(me);
        model.addAttribute("myTheses", myTheses);

        if (myTheses.size() == 1) {
            return "redirect:/didaskon/diplwmatiki/" + myTheses.get(0).getId();
        }

        // Safe empty state
        model.addAttribute("thesis", null);
        model.addAttribute("committee", List.of());
        model.addAttribute("amSupervisor", false);
        model.addAttribute("twoYearsPassed", false);
        model.addAttribute("iAmInvolved", false);
        model.addAttribute("myNotes", List.of());
        model.addAttribute("latestDraft", null);
        model.addAttribute("presentation", null);
        model.addAttribute("grades", List.of());
        model.addAttribute("canCancelPending", false);
        model.addAttribute("canCancelActive", false);
        model.addAttribute("canMoveToUnderReview", false);
        model.addAttribute("isUnderReview", false);
        return "didaskon/diacheirisi";
    }
}
