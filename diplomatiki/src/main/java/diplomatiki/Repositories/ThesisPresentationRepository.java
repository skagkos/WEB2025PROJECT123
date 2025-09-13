package diplomatiki.Repositories;

import diplomatiki.entity.ThesisPresentation;
import diplomatiki.entity.Thesis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ThesisPresentationRepository extends JpaRepository<ThesisPresentation, Integer> {

    // Τελευταία (πιο πρόσφατη) παρουσίαση για μια διπλωματική
    Optional<ThesisPresentation> findFirstByThesis_IdOrderByPresentationDateDesc(Integer thesisId);

    // Παρουσίαση για συγκεκριμένη διπλωματική (αν υπάρχει μία-προς-μία σχέση)
    Optional<ThesisPresentation> findByThesis(Thesis thesis);
}
