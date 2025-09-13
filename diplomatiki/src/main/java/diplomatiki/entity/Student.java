package diplomatiki.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
@Table(
        name = "students",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_students_am", columnNames = "am")
        }
)
public class Student {

    @Id
    @Column(name = "student_id", nullable = false)
    private Integer id; // ίδιο με users.user_id (PK=FK με MapsId)

    @OneToOne
    @MapsId
    @JoinColumn(name = "student_id", foreignKey = @ForeignKey(name = "fk_students_users"))
    private User user;

    @NotBlank
    @Size(max = 20)
    @Column(name = "am", nullable = false, length = 20, unique = true)
    private String am;

    @NotBlank
    @Size(max = 255)
    @Column(name = "full_name", nullable = false, length = 255)
    private String fullName;

    // ✅ VARCHAR για να ταιριάζει με το schema (όχι LOB/TEXT)
    @Size(max = 300)
    @Column(name = "address", length = 300)
    private String address;

    @Size(max = 20)
    @Column(name = "phone_mobile", length = 20)
    private String phoneMobile;

    @Size(max = 20)
    @Column(name = "phone_landline", length = 20)
    private String phoneLandline;

    // --- Getters / Setters ---
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getAm() { return am; }
    public void setAm(String am) { this.am = am; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getPhoneMobile() { return phoneMobile; }
    public void setPhoneMobile(String phoneMobile) { this.phoneMobile = phoneMobile; }

    public String getPhoneLandline() { return phoneLandline; }
    public void setPhoneLandline(String phoneLandline) { this.phoneLandline = phoneLandline; }

    // --- equals / hashCode μόνο με βάση το id ---
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Student)) return false;
        Student other = (Student) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return 31; }
}
