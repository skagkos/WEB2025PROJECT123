package diplomatiki.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "thesis_drafts")
public class ThesisDraft {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "draft_id")
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "thesis_id", nullable = false)
    private Thesis thesis;

    @Column(name = "draft_file_path")
    private String draftFilePath;

    @Column(name = "additional_links")
    private String additionalLinks;

    @Column(name = "upload_date", nullable = false)
    private LocalDateTime uploadDate = LocalDateTime.now();

    // getters/setters
    public Integer getId() { return id; }
    public Thesis getThesis() { return thesis; }
    public void setThesis(Thesis thesis) { this.thesis = thesis; }
    public String getDraftFilePath() { return draftFilePath; }
    public void setDraftFilePath(String draftFilePath) { this.draftFilePath = draftFilePath; }
    public String getAdditionalLinks() { return additionalLinks; }
    public void setAdditionalLinks(String additionalLinks) { this.additionalLinks = additionalLinks; }
    public LocalDateTime getUploadDate() { return uploadDate; }
    public void setUploadDate(LocalDateTime uploadDate) { this.uploadDate = uploadDate; }
}
