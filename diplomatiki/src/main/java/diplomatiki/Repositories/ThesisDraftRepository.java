package diplomatiki.Repositories;

import diplomatiki.entity.ThesisDraft;
import diplomatiki.entity.Thesis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ThesisDraftRepository extends JpaRepository<ThesisDraft, Integer> {
    Optional<ThesisDraft> findTop1ByThesisOrderByUploadDateDesc(Thesis thesis);
}
