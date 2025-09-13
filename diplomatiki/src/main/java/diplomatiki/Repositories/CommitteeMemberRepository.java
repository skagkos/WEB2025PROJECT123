package diplomatiki.Repositories;

import diplomatiki.entity.CommitteeMember;
import diplomatiki.entity.Professor;
import diplomatiki.entity.Thesis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CommitteeMemberRepository extends JpaRepository<CommitteeMember, Integer> {

    // Εκκρεμείς προσκλήσεις για καθηγητή
    List<CommitteeMember> findByProfessorAndAcceptedIsNull(Professor professor);
    List<CommitteeMember> findByProfessorAndAcceptedIsNullOrderByInvitationDateDesc(Professor professor);

    // Εκκρεμείς για επιβλέποντα (μέσω thesis.topic.professor)
    List<CommitteeMember> findByThesis_Topic_ProfessorAndAcceptedIsNull(Professor professor);
    List<CommitteeMember> findByThesis_Topic_ProfessorAndAcceptedIsNullOrderByInvitationDateDesc(Professor professor);

    // Όλα τα μέλη επιτροπής μιας διπλωματικής
    List<CommitteeMember> findByThesis(Thesis thesis);
    List<CommitteeMember> findByThesisOrderByInvitationDateAsc(Thesis thesis);

    // Helpers
    List<CommitteeMember> findByProfessorAndAcceptedTrue(Professor professor);

    boolean existsByThesisAndProfessorAndAcceptedTrue(Thesis thesis, Professor professor);

    void deleteByThesis(Thesis thesis);

    // JPQL helpers
    @Query("""
           select count(distinct cm.thesis.id)
           from CommitteeMember cm
           where cm.professor = :prof and cm.accepted = true
           """)
    long countDistinctThesisWhereProfessorAccepted(@Param("prof") Professor prof);

    @Query("""
           select distinct cm.thesis.id
           from CommitteeMember cm
           where cm.professor = :prof and cm.accepted = true
           """)
    List<Integer> distinctThesisIdsWhereProfessorAccepted(@Param("prof") Professor prof);
}
