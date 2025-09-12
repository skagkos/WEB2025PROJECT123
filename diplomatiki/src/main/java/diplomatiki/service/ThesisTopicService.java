package diplomatiki.service;

import diplomatiki.Repositories.ThesisTopicRepository;
import diplomatiki.Repositories.ProfessorRepository;
import diplomatiki.entity.Professor;
import diplomatiki.entity.ThesisTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

@Service
public class ThesisTopicService {

    private final ThesisTopicRepository repo;
    private final ProfessorRepository professorRepo;

    public ThesisTopicService(ThesisTopicRepository repo, ProfessorRepository professorRepo) {
        this.repo = repo;
        this.professorRepo = professorRepo;
    }

    @Value("${app.uploads.topics-dir:uploads/topics}")
    private String topicsDir;

    public List<ThesisTopic> listForProfessor(Integer professorId) {
        return repo.findByProfessor_IdOrderByIdDesc(professorId);
    }

    @Transactional
    public ThesisTopic createTopic(Integer professorId, String title, String summary, MultipartFile pdf) throws IOException {
        Professor professor = professorRepo.findById(professorId)
                .orElseThrow(() -> new IllegalArgumentException("Professor not found: " + professorId));

        ThesisTopic t = new ThesisTopic();
        t.setProfessor(professor);
        t.setTitle(title);
        t.setSummary(summary);

        if (pdf != null && !pdf.isEmpty()) {
            String filename = sanitize(pdf.getOriginalFilename());
            String storedName = System.currentTimeMillis() + "_" + filename;

            Path dir = Path.of(topicsDir);
            Files.createDirectories(dir);

            Path dest = dir.resolve(storedName);
            Files.copy(pdf.getInputStream(), dest, StandardCopyOption.REPLACE_EXISTING);
            t.setDescriptionPdfPath(dest.toString().replace("\\", "/"));
        }

        return repo.save(t);
    }

    public Resource getPdf(Integer topicId) {
        return repo.findById(topicId)
                .filter(t -> t.getDescriptionPdfPath() != null)
                .map(t -> (Resource) new FileSystemResource(t.getDescriptionPdfPath()))
                .orElse(null);
    }

    private String sanitize(String name) {
        String cleaned = StringUtils.hasText(name) ? name : "file.pdf";
        return cleaned.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
