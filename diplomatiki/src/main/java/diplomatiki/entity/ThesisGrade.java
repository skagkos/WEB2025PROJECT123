package diplomatiki.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(
        name = "thesis_grades",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_thesis_grade_professor",
                        columnNames = {"thesis_id", "professor_id"}
                )
        }
)
public class ThesisGrade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "grade_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "thesis_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_grade_thesis")
    )
    private Thesis thesis;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "professor_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_grade_professor")
    )
    private Professor professor;

    @Column(name = "overall_grade", nullable = false, precision = 4, scale = 2)
    private BigDecimal overallGrade;

    // ❗ ΑΦΑΙΡΕΘΗΚΕ το @Lob για να ταιριάζει με TEXT/LONGVARCHAR στο schema
    @Size(max = 2000)
    @Column(name = "details", length = 2000)
    private String details;

    // Ταιριάζει με DATE στη ΒΔ
    @Column(name = "submitted_at")
    private LocalDate submittedAt;

    // === Getters & Setters ===
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Thesis getThesis() { return thesis; }
    public void setThesis(Thesis thesis) { this.thesis = thesis; }

    public Professor getProfessor() { return professor; }
    public void setProfessor(Professor professor) { this.professor = professor; }

    public BigDecimal getOverallGrade() { return overallGrade; }
    public void setOverallGrade(BigDecimal overallGrade) { this.overallGrade = overallGrade; }

    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }

    public LocalDate getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDate submittedAt) { this.submittedAt = submittedAt; }

    // === equals & hashCode (με βάση το id) ===
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ThesisGrade)) return false;
        ThesisGrade other = (ThesisGrade) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return 31; }
}
