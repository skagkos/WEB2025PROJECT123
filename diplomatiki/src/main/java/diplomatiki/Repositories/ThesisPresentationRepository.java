package diplomatiki.Repositories;

import diplomatiki.entity.ThesisPresentation;
import diplomatiki.entity.Thesis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ThesisPresentationRepository extends JpaRepository<ThesisPresentation, Integer> {
    Optional<ThesisPresentation> findByThesis(Thesis thesis);
}
