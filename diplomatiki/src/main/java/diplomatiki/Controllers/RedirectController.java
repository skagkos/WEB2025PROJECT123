package diplomatiki.Controllers;

import diplomatiki.Repositories.UserRepository;
import diplomatiki.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;

@Controller
public class RedirectController {

    private final UserRepository userRepository;

    @Autowired
    public RedirectController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/redirect")
    public String redirectAfterLogin(Principal principal) {
        if (principal == null) {
            return "redirect:/login";
        }

        User user = userRepository.findByUsername(principal.getName()).orElse(null);
        if (user == null || user.getRole() == null) {
            return "redirect:/login";
        }

        switch (user.getRole()) {
            case student:
                return "redirect:/foithths/foithths"; // templates/foithths/foithths.html
            case professor:
                return "redirect:/didaskon";
            case secretary:
                return "redirect:/gramateia";
            default:
                return "redirect:/login";
        }
    }
}
