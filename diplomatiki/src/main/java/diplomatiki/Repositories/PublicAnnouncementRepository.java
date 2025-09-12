package diplomatiki.Repositories;

import diplomatiki.entity.PublicAnnouncement;
import diplomatiki.entity.Thesis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PublicAnnouncementRepository extends JpaRepository<PublicAnnouncement, Integer> {
    Optional<PublicAnnouncement> findTop1ByThesisOrderByAnnouncementDateDesc(Thesis thesis);
}
