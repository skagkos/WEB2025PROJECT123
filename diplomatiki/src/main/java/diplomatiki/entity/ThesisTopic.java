package diplomatiki.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "thesis_topics")
public class ThesisTopic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "topic_id")
    private Integer id;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    // ✅ VARCHAR για να ταιριάζει με το schema (όχι LOB/CLOB)
    @Column(name = "summary", length = 255)
    private String summary;

    @Column(name = "description_pdf_path", length = 255)
    private String descriptionPdfPath;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "professor_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_topic_professor")
    )
    private Professor professor;

    @Column(name = "is_assigned", nullable = false)
    private boolean assigned = false;

    // --- Constructors ---
    public ThesisTopic() {}

    // --- Getters & Setters ---
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public String getDescriptionPdfPath() { return descriptionPdfPath; }
    public void setDescriptionPdfPath(String descriptionPdfPath) { this.descriptionPdfPath = descriptionPdfPath; }

    public Professor getProfessor() { return professor; }
    public void setProfessor(Professor professor) { this.professor = professor; }

    public boolean isAssigned() { return assigned; }
    public void setAssigned(boolean assigned) { this.assigned = assigned; }

    // --- equals & hashCode με βάση το id ---
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ThesisTopic)) return false;
        ThesisTopic other = (ThesisTopic) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return 31; }
}
