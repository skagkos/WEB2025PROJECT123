package diplomatiki.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "thesis_notes")
public class ThesisNote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "note_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "thesis_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_note_thesis"))
    private Thesis thesis;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "professor_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_note_professor"))
    private Professor professor;

    @Column(name = "note_text", nullable = false, length = 300)
    private String noteText;

    // Ταιριάζει με DATE στη ΒΔ
    @Column(name = "created_at")
    private LocalDate createdAt;

    // === Getters & Setters ===
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Thesis getThesis() { return thesis; }
    public void setThesis(Thesis thesis) { this.thesis = thesis; }

    public Professor getProfessor() { return professor; }
    public void setProfessor(Professor professor) { this.professor = professor; }

    public String getNoteText() { return noteText; }
    public void setNoteText(String noteText) { this.noteText = noteText; }

    public LocalDate getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDate createdAt) { this.createdAt = createdAt; }

    // === equals & hashCode με βάση το id ===
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ThesisNote)) return false;
        ThesisNote other = (ThesisNote) o;
        return id != null && id.equals(other.id);
    }
    @Override
    public int hashCode() { return 31; }
}
