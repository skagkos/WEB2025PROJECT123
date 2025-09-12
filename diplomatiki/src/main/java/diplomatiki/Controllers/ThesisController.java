package diplomatiki.Controllers;

import diplomatiki.service.ThesisService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/didaskon")
public class ThesisController {

    private final ThesisService thesisService;

    public ThesisController(ThesisService thesisService) {
        this.thesisService = thesisService;
    }

    // — ΜΟΝΟ actions, ΧΩΡΙΣ GET /lista_diplwmatikon —

    @PostMapping("/save_note")
    public String saveNote(@RequestParam Integer thesisId,
                           @RequestParam Integer professorId,
                           @RequestParam String noteText,
                           HttpServletRequest request) {
        thesisService.saveNote(thesisId, professorId, noteText);
        return "redirect:" + request.getHeader("Referer");
    }

    @PostMapping("/cancel_assignment")
    public String cancelAssignment(@RequestParam Integer thesisId,
                                   @RequestParam String reason,
                                   HttpServletRequest request) {
        thesisService.cancelAssignment(thesisId, reason);
        return "redirect:" + request.getHeader("Referer");
    }

    @PostMapping("/submit_grade")
    public String submitGrade(@RequestParam Integer thesisId,
                              @RequestParam Integer professorId,
                              @RequestParam Double grade,
                              @RequestParam(required = false) String details,
                              HttpServletRequest request) {
        thesisService.submitGrade(thesisId, professorId, grade, details);
        return "redirect:" + request.getHeader("Referer");
    }
}
