package diplomatiki.Repositories;

import diplomatiki.entity.Professor;
import diplomatiki.entity.Student;
import diplomatiki.entity.Thesis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ThesisRepository extends JpaRepository<Thesis, Integer> {

    // ---- Βασικά φίλτρα ----
    List<Thesis> findByTopic_Professor(Professor professor);
    List<Thesis> findByStatus(String status);
    List<Thesis> findByStatusIn(Collection<String> statuses); // case-sensitive IN

    // Μετρήσεις / επιπλέον φίλτρα
    long countByTopic_Professor(Professor professor);
    List<Thesis> findByTopic_ProfessorAndStatusIgnoreCase(Professor professor, String status);
    List<Thesis> findByStudentAndStatusIn(Student student, List<String> statuses);
    List<Thesis> findByStatusInOrderByAssignmentDateDesc(List<String> statuses);

    // Συσχετίσεις με Student/Topic ids
    Optional<Thesis> findByStudent_IdAndTopic_Id(Integer studentId, Integer topicId);
    Optional<Thesis> findFirstByStudent_IdOrderByIdDesc(Integer studentId);

    // ---- JPQL με fetch joins & case/trim normalisation ----
    /**
     * Πέρνα lower-case τιμές στο :statuses (π.χ. List.of("active","pending")).
     * Κάνει fetch: Thesis.topic → ThesisTopic.professor → Professor.user και Thesis.student.
     */
    @Query("""
           select distinct t
           from Thesis t
           left join fetch t.topic tp
           left join fetch tp.professor pr
           left join fetch pr.user u
           left join fetch t.student s
           where lower(trim(t.status)) in :statuses
           """)
    List<Thesis> findActiveOrPending(@Param("statuses") Collection<String> statuses);

    // ---- Helpers για “τελευταία” ανά φοιτητή/κατάσταση ----
    Optional<Thesis> findTopByStudent_IdAndStatusOrderByAssignmentDateDesc(Integer studentId, String status);
    Optional<Thesis> findTopByStudent_IdOrderByAssignmentDateDesc(Integer studentId);

    // ---- Native εναλλακτικές ----
    @Query(value = """
           select * from thesis t
           where lower(trim(t.status)) in (:statuses)
           """, nativeQuery = true)
    List<Thesis> findActiveOrPendingNative(@Param("statuses") Collection<String> statuses);

    @Query(value = "select status, count(*) from thesis group by status", nativeQuery = true)
    List<Object[]> countByStatusNative();
}
