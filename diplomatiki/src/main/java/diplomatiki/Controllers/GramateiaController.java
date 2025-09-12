// src/main/java/diplomatiki/Controllers/GramateiaController.java
package diplomatiki.Controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import diplomatiki.Repositories.ProfessorRepository;
import diplomatiki.Repositories.StudentRepository;
import diplomatiki.Repositories.ThesisTopicRepository;
import diplomatiki.entity.Thesis;
import diplomatiki.entity.ThesisTopic;
import diplomatiki.service.GrammateiaThesisService;
import diplomatiki.service.ThesisForm;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

@Controller
public class GramateiaController {

    private static final String STATUS_ACTIVE = "Ενεργή";
    private static final String STATUS_UNDER_EXAM = "Υπό Εξέταση";
    private static final String STATUS_COMPLETED = "Περατωμένη";
    private static final String STATUS_CANCELED = "Ακυρωμένη";

    private final StudentRepository studentRepo;
    private final ThesisTopicRepository topicRepo;
    private final ProfessorRepository professorRepo;
    private final GrammateiaThesisService grammateiaService;
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

    public GramateiaController(StudentRepository studentRepo,
                               ThesisTopicRepository topicRepo,
                               ProfessorRepository professorRepo,
                               GrammateiaThesisService grammateiaService) {
        this.studentRepo = studentRepo;
        this.topicRepo = topicRepo;
        this.professorRepo = professorRepo;
        this.grammateiaService = grammateiaService;
    }

    // Αρχική σελίδα Γραμματείας
    @GetMapping("/gramateia")
    public String main() { return "gramateia/gramateia_main"; }

    // ===== ΝΕΑ ΡΟΗ: Επιλογή & Route =====

    // (0) Redirect από το παλιό URL στην καινούρια λίστα
    @GetMapping("/gramateia/gramateia_diplomatiki")
    public String redirectOldDiplomatiki() {
        return "redirect:/gramateia/epilogi";
    }

    // (1) Επιλογή διπλωματικής (όλες – ομαδοποιημένες κατά status)
    @GetMapping("/gramateia/epilogi")
    public String epilogi(Model model) {
        List<Thesis> all = grammateiaService.fetchThesesByStatuses(
                List.of(STATUS_ACTIVE, STATUS_UNDER_EXAM, STATUS_COMPLETED, STATUS_CANCELED)
        );

        all.sort(Comparator
                .comparing((Thesis t) -> orderByStatus(t.getStatus()))
                .thenComparing(t -> Optional.ofNullable(t.getTopic())
                        .map(ThesisTopic::getTitle).orElse(""), String.CASE_INSENSITIVE_ORDER));

        model.addAttribute("theses", all);
        return "gramateia/epilogi_thesis";
    }

    private int orderByStatus(String s) {
        if (STATUS_ACTIVE.equals(s)) return 0;
        if (STATUS_UNDER_EXAM.equals(s)) return 1;
        if (STATUS_COMPLETED.equals(s)) return 2;
        if (STATUS_CANCELED.equals(s)) return 3;
        return 9;
    }

    // (2) Route ανάλογα με status
    @GetMapping("/gramateia/de/route")
    public String routeByStatus(@RequestParam Integer id, RedirectAttributes ra) {
        Thesis th = grammateiaService.getThesisOrThrow(id);
        String st = th.getStatus();
        if (STATUS_ACTIVE.equals(st)) {
            return "redirect:/gramateia/de/energi?id=" + id;
        } else if (STATUS_UNDER_EXAM.equals(st)) {
            return "redirect:/gramateia/de/ypoexetasi?id=" + id;
        } else {
            return "redirect:/gramateia/de/" + id; // completed/canceled read-only
        }
    }

    // (3) Σελίδα Ενεργής: ΑΠ & Ακύρωση
    @GetMapping("/gramateia/de/energi")
    public String energiForm(@RequestParam Integer id, Model model, RedirectAttributes ra) {
        Thesis th = grammateiaService.getThesisOrThrow(id);
        if (!STATUS_ACTIVE.equals(th.getStatus())) {
            ra.addFlashAttribute("error", "Η διπλωματική δεν είναι πλέον «Ενεργή».");
            return "redirect:/gramateia/de/route?id=" + id;
        }
        model.addAttribute("thesis", th);
        return "gramateia/de_energi";
    }

    @PostMapping("/gramateia/de/energi/ap")
    public String energiSaveAp(@RequestParam Integer id,
                               @RequestParam String apGs,
                               RedirectAttributes ra) {
        try {
            if (!StringUtils.hasText(apGs)) {
                ra.addFlashAttribute("error", "Δώσε ΑΠ ΓΣ.");
                return "redirect:/gramateia/de/energi?id=" + id;
            }
            grammateiaService.saveApForThesisId(id, apGs);
            ra.addFlashAttribute("msg", "Καταχωρήθηκε ο ΑΠ ΓΣ.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", "Σφάλμα: " + ex.getMessage());
        }
        return "redirect:/gramateia/de/energi?id=" + id;
    }

    @PostMapping("/gramateia/de/energi/cancel")
    public String energiCancel(@RequestParam Integer id,
                               @RequestParam Integer cancelGsNumber,
                               @RequestParam Integer cancelGsYear,
                               @RequestParam(required = false) String cancelReason,
                               RedirectAttributes ra) {
        try {
            if (cancelGsNumber == null || cancelGsYear == null) {
                ra.addFlashAttribute("error", "Συμπλήρωσε αριθμό και έτος ΓΣ για την ακύρωση.");
                return "redirect:/gramateia/de/energi?id=" + id;
            }
            if (cancelGsYear < 1950 || cancelGsYear > 2100) {
                ra.addFlashAttribute("error", "Έτος ΓΣ εκτός ορίων (1950–2100).");
                return "redirect:/gramateia/de/energi?id=" + id;
            }
            if (!StringUtils.hasText(cancelReason)) {
                cancelReason = "κατόπιν αίτησης φοιτητή/τριας";
            }
            grammateiaService.cancelThesisById(id, cancelGsNumber, cancelGsYear, cancelReason);
            ra.addFlashAttribute("msg", "Η ανάθεση ακυρώθηκε (ΓΣ " + cancelGsNumber + "/" + cancelGsYear + ").");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", "Σφάλμα: " + ex.getMessage());
        }
        return "redirect:/gramateia/gramateia_provoli_de";
    }

    // (4) Σελίδα Υπό Εξέταση: Ολοκλήρωση
    @GetMapping("/gramateia/de/ypoexetasi")
    public String ypoexetasiForm(@RequestParam Integer id, Model model, RedirectAttributes ra) {
        Thesis th = grammateiaService.getThesisOrThrow(id);
        if (!STATUS_UNDER_EXAM.equals(th.getStatus())) {
            ra.addFlashAttribute("error", "Η διπλωματική δεν είναι «Υπό Εξέταση».");
            return "redirect:/gramateia/de/route?id=" + id;
        }
        model.addAttribute("thesis", th);
        return "gramateia/de_ypoexetasi";
    }

    @PostMapping("/gramateia/de/ypoexetasi/complete")
    public String ypoexetasiComplete(@RequestParam Integer id,
                                     @RequestParam BigDecimal grade,
                                     @RequestParam String nemertesUrl,
                                     RedirectAttributes ra) {
        try {
            if (grade == null || grade.compareTo(new BigDecimal("0")) < 0 || grade.compareTo(new BigDecimal("10")) > 0) {
                ra.addFlashAttribute("error", "Ο βαθμός πρέπει να είναι 0–10.");
                return "redirect:/gramateia/de/ypoexetasi?id=" + id;
            }
            if (!StringUtils.hasText(nemertesUrl)
                    || !(nemertesUrl.startsWith("http://") || nemertesUrl.startsWith("https://"))) {
                ra.addFlashAttribute("error", "Δώσε έγκυρο URL προς τον Νημερτή.");
                return "redirect:/gramateia/de/ypoexetasi?id=" + id;
            }
            grammateiaService.completeThesisById(id, grade, nemertesUrl);
            ra.addFlashAttribute("msg", "Η διπλωματική περατώθηκε.");
            return "redirect:/gramateia/de/" + id;
        } catch (Exception ex) {
            ra.addFlashAttribute("error", "Σφάλμα: " + ex.getMessage());
            return "redirect:/gramateia/de/ypoexetasi?id=" + id;
        }
    }

    // ===== Προβολές / λεπτομέρειες =====

    @GetMapping("/gramateia/gramateia_provoli_de")
    public String provoliDe(Model model,
                            @RequestParam(value = "status", required = false) List<String> statusFilter) {

        List<String> allStatuses = List.of(STATUS_ACTIVE, STATUS_UNDER_EXAM, STATUS_COMPLETED, STATUS_CANCELED);

        List<String> statuses;
        if (statusFilter == null || statusFilter.isEmpty()) {
            statuses = allStatuses;
        } else if (statusFilter.size() == 1 && "all".equalsIgnoreCase(statusFilter.get(0))) {
            statuses = allStatuses;
        } else {
            statuses = statusFilter.stream()
                    .filter(StringUtils::hasText)
                    .map(String::trim)
                    .collect(Collectors.toList());
        }

        List<Thesis> theses = grammateiaService.fetchThesesByStatuses(statuses);
        Map<Integer, String> committeeNames = grammateiaService.committeeNamesFor(theses);
        Map<Integer, Long> daysSince = grammateiaService.daysSinceAssignmentFor(theses);

        model.addAttribute("theses", theses);
        model.addAttribute("committeeNames", committeeNames);
        model.addAttribute("daysSince", daysSince);
        model.addAttribute("statusesShown", statuses);
        return "gramateia/gramateia_provoli_de";
    }

    // Read-only λεπτομέρειες μιας ΔΕ
    @GetMapping("/gramateia/de/{id}")
    public String deDetails(@PathVariable Integer id, Model model) {
        Thesis thesis = grammateiaService.getThesisOrThrow(id);
        List<String> committee = grammateiaService.committeeNamesList(thesis);
        Long days = grammateiaService.daysSinceAssignment(thesis);

        model.addAttribute("thesis", thesis);
        model.addAttribute("committee", committee);
        model.addAttribute("daysSince", days);
        return "gramateia/gramateia_provoli_de_detail";
    }

    // ===== Import JSON =====

    @GetMapping("/gramateia/gramateia_import_json")
    public String importJson() { return "gramateia/gramateia_import_json"; }

    @PostMapping("/gramateia/gramateia_import_json")
    public String handleImportJson(@RequestParam(value = "file", required = false) MultipartFile file,
                                   @RequestParam(value = "jsonText", required = false) String jsonText,
                                   RedirectAttributes ra) {
        try {
            String payload = null;
            if (file != null && !file.isEmpty()) {
                payload = new String(file.getBytes(), StandardCharsets.UTF_8);
            } else if (StringUtils.hasText(jsonText)) {
                payload = jsonText;
            }
            if (!StringUtils.hasText(payload)) {
                ra.addFlashAttribute("error", "Δώσε αρχείο ή επικόλλησε JSON.");
                return "redirect:/gramateia/gramateia_import_json";
            }

            ImportPayload data = mapper.readValue(payload, ImportPayload.class);
            List<String> errors = validateImport(data);
            if (!errors.isEmpty()) {
                ra.addFlashAttribute("error", "Σφάλματα: " + String.join(" | ", errors));
                return "redirect:/gramateia/gramateia_import_json";
            }

            int stCount = grammateiaService.importStudents(data.getStudents());
            int prCount = grammateiaService.importProfessors(data.getProfessors());

            ra.addFlashAttribute("msg", "Επιτυχής εισαγωγή: " + stCount + " φοιτητές, " + prCount + " διδάσκοντες.");
            return "redirect:/gramateia/gramateia_import_json";
        } catch (Exception ex) {
            ra.addFlashAttribute("error", "Αποτυχία εισαγωγής: " + ex.getMessage());
            return "redirect:/gramateia/gramateia_import_json";
        }
    }

    // ===== AJAX: προεπισκόπηση θέματος =====
    @GetMapping("/gramateia/api/topics/{id}")
    @ResponseBody
    public ResponseEntity<?> topicPreview(@PathVariable Integer id) {
        Optional<ThesisTopic> opt = topicRepo.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        ThesisTopic t = opt.get();
        Map<String, Object> dto = new LinkedHashMap<>();
        dto.put("id", t.getId());
        dto.put("title", t.getTitle());
        dto.put("summary", t.getSummary());
        dto.put("descriptionPdfPath", t.getDescriptionPdfPath());
        return ResponseEntity.ok(dto);
    }

    // ===== Helpers για Import JSON =====
    private List<String> validateImport(ImportPayload p) {
        List<String> errs = new ArrayList<>();
        if (p == null) { errs.add("Κενό payload."); return errs; }

        if (p.getStudents() != null) {
            for (int i = 0; i < p.getStudents().size(); i++) {
                StudentImportDTO s = p.getStudents().get(i);
                if (!StringUtils.hasText(s.getFirstName()) || !StringUtils.hasText(s.getLastName()))
                    errs.add("Student[" + i + "]: firstName/lastName απαιτούνται.");
            }
        }
        if (p.getProfessors() != null) {
            for (int i = 0; i < p.getProfessors().size(); i++) {
                ProfessorImportDTO pr = p.getProfessors().get(i);
                if (!StringUtils.hasText(pr.getFirstName()) || !StringUtils.hasText(pr.getLastName()))
                    errs.add("Professor[" + i + "]: firstName/lastName απαιτούνται.");
            }
        }
        return errs;
    }

    // ===== Payload & DTOs για import =====
    public static class ImportPayload {
        private List<StudentImportDTO> students = new ArrayList<>();
        private List<ProfessorImportDTO> professors = new ArrayList<>();
        public List<StudentImportDTO> getStudents() { return students; }
        public void setStudents(List<StudentImportDTO> students) { this.students = Objects.requireNonNullElseGet(students, ArrayList::new); }
        public List<ProfessorImportDTO> getProfessors() { return professors; }
        public void setProfessors(List<ProfessorImportDTO> professors) { this.professors = Objects.requireNonNullElseGet(professors, ArrayList::new); }
    }
    public static class StudentImportDTO {
        private String am, firstName, lastName, email, phone, department;
        public String getAm() { return am; } public void setAm(String am) { this.am = am; }
        public String getFirstName() { return firstName; } public void setFirstName(String firstName) { this.firstName = firstName; }
        public String getLastName() { return lastName; } public void setLastName(String lastName) { this.lastName = lastName; }
        public String getEmail() { return email; } public void setEmail(String email) { this.email = email; }
        public String getPhone() { return phone; } public void setPhone(String phone) { this.phone = phone; }
        public String getDepartment() { return department; } public void setDepartment(String department) { this.department = department; }
    }
    public static class ProfessorImportDTO {
        private String title, firstName, lastName, email, office, phone;
        public String getTitle() { return title; } public void setTitle(String title) { this.title = title; }
        public String getFirstName() { return firstName; } public void setFirstName(String firstName) { this.firstName = firstName; }
        public String getLastName() { return lastName; } public void setLastName(String lastName) { this.lastName = lastName; }
        public String getEmail() { return email; } public void setEmail(String email) { this.email = email; }
        public String getOffice() { return office; } public void setOffice(String office) { this.office = office; }
        public String getPhone() { return phone; } public void setPhone(String phone) { this.phone = phone; }
    }
}
