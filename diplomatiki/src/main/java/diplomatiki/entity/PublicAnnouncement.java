package diplomatiki.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "public_announcements")
public class PublicAnnouncement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "announcement_id")
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "thesis_id", nullable = false)
    private Thesis thesis;

    @Column(name = "announcement_date", nullable = false)
    private LocalDateTime announcementDate = LocalDateTime.now();

    // getters/setters
    public Integer getId() { return id; }
    public Thesis getThesis() { return thesis; }
    public void setThesis(Thesis thesis) { this.thesis = thesis; }
    public LocalDateTime getAnnouncementDate() { return announcementDate; }
    public void setAnnouncementDate(LocalDateTime announcementDate) { this.announcementDate = announcementDate; }
}
