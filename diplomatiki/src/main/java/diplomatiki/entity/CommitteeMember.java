package diplomatiki.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

@Entity
@Table(
        name = "committee_members",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_committee_thesis_professor",
                        columnNames = {"thesis_id", "professor_id"}
                )
        }
)
public class CommitteeMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "committee_id")
    private Integer id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "thesis_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_committee_thesis"))
    private Thesis thesis;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "professor_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_committee_professor"))
    private Professor professor;

    public enum Role {
        supervisor,
        member
    }

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    // null = σε αναμονή, true/false = απάντηση
    @Column
    private Boolean accepted;

    @Column(name = "invitation_date")
    private LocalDate invitationDate;

    @Column(name = "response_date")
    private LocalDate responseDate;

    // === Getters & Setters ===
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Thesis getThesis() { return thesis; }
    public void setThesis(Thesis thesis) { this.thesis = thesis; }
    public Professor getProfessor() { return professor; }
    public void setProfessor(Professor professor) { this.professor = professor; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public Boolean getAccepted() { return accepted; }
    public void setAccepted(Boolean accepted) { this.accepted = accepted; }
    public LocalDate getInvitationDate() { return invitationDate; }
    public void setInvitationDate(LocalDate invitationDate) { this.invitationDate = invitationDate; }
    public LocalDate getResponseDate() { return responseDate; }
    public void setResponseDate(LocalDate responseDate) { this.responseDate = responseDate; }

    // === equals & hashCode ===
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CommitteeMember)) return false;
        CommitteeMember other = (CommitteeMember) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return 31;
    }
}
