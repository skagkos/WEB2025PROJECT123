package diplomatiki.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "thesis_topics")
public class ThesisTopic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "topic_id")
    private Integer id; // INT στη βάση

    @Column(nullable = false, length = 255)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String summary;

    @Column(name = "description_pdf_path", length = 255)
    private String descriptionPdfPath;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "professor_id", nullable = false)
    private Professor professor;

    @Column(name = "is_assigned")
    private Boolean assigned = Boolean.FALSE;

    public ThesisTopic() {}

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
    public Boolean getAssigned() { return assigned; }
    public void setAssigned(Boolean assigned) { this.assigned = assigned; }
}
