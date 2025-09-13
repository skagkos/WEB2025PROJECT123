package diplomatiki.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "thesis_presentation")
public class ThesisPresentation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "presentation_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "thesis_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_presentation_thesis")
    )
    private Thesis thesis;

    @Column(name = "presentation_date", nullable = false)
    private LocalDateTime presentationDate;

    public enum Type {
        in_person,
        online
    }

    @Enumerated(EnumType.STRING)
    @Column(name = "presentation_type", nullable = false, length = 20)
    private Type presentationType;

    @Column(name = "location_or_link", nullable = false, length = 255)
    private String locationOrLink;

    // ❗ Αφαίρεση @Lob για να μην περιμένει CLOB/tinytext — ταιριάζει με TEXT/LONGVARCHAR
    @Column(name = "announcement_text", length = 4000)
    private String announcementText;

    // -------- Getters / Setters --------
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Thesis getThesis() { return thesis; }
    public void setThesis(Thesis thesis) { this.thesis = thesis; }

    public LocalDateTime getPresentationDate() { return presentationDate; }
    public void setPresentationDate(LocalDateTime presentationDate) { this.presentationDate = presentationDate; }

    public Type getPresentationType() { return presentationType; }
    public void setPresentationType(Type presentationType) { this.presentationType = presentationType; }

    public String getLocationOrLink() { return locationOrLink; }
    public void setLocationOrLink(String locationOrLink) { this.locationOrLink = locationOrLink; }

    public String getAnnouncementText() { return announcementText; }
    public void setAnnouncementText(String announcementText) { this.announcementText = announcementText; }

    // equals & hashCode
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ThesisPresentation)) return false;
        ThesisPresentation other = (ThesisPresentation) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return 31; }
}
