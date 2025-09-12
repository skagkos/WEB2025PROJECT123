// src/main/java/diplomatiki/entity/Student.java
package diplomatiki.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "students")
public class Student {

    @Id
    @Column(name = "student_id")
    private Integer id; // INT στη ΒΔ, ίδιο με users.user_id

    @OneToOne
    @MapsId
    @JoinColumn(name = "student_id") // FK -> users.user_id
    private User user;

    @Column(name = "am", nullable = false, unique = true, length = 20)
    private String am;

    @Column(name = "full_name", nullable = false, length = 255)
    private String fullName;

    @Column(columnDefinition = "TEXT")
    private String address;

    @Column(name = "phone_mobile", length = 20)
    private String phoneMobile;

    @Column(name = "phone_landline", length = 20)
    private String phoneLandline;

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
}
