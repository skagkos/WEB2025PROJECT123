package diplomatiki.Controllers;

import diplomatiki.entity.ThesisTopic;
import diplomatiki.service.ThesisTopicService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.Principal;
import java.util.List;

@Controller
@RequestMapping("/didaskon/topics")
public class ThesisTopicController {

    private final ThesisTopicService service;

    public ThesisTopicController(ThesisTopicService service) {
        this.service = service;
    }

    @GetMapping
    public String list(@RequestParam(name = "professorId") Integer professorId,
                       Model model, Principal principal) {
        List<ThesisTopic> topics = service.listForProfessor(professorId);
        model.addAttribute("topics", topics);
        model.addAttribute("professorId", professorId);
        return "didaskon/topics";
    }

    @PostMapping
    public String create(@RequestParam("professorId") Integer professorId,
                         @RequestParam("title") String title,
                         @RequestParam("summary") String summary,
                         @RequestParam("pdf") MultipartFile pdf,
                         Model model) throws IOException {
        service.createTopic(professorId, title, summary, pdf);
        return "redirect:/didaskon/topics?professorId=" + professorId;
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<Resource> viewPdf(@PathVariable Integer id) {
        Resource pdf = service.getPdf(id);
        if (pdf == null || !pdf.exists()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + pdf.getFilename() + "\"")
                .body(pdf);
    }
}
