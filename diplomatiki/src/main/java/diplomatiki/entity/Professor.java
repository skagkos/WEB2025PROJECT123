// src/main/java/diplomatiki/entity/Professor.java
package diplomatiki.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "professors")
public class Professor {

    @Id
    @Column(name = "professor_id")
    private Integer id; // INT, ίδιο με users.user_id

    @OneToOne
    @MapsId
    @JoinColumn(name = "professor_id") // shared PK με users.user_id
    private User user;

    @Column(name = "full_name", length = 255) // ταιριάζει με schema
    private String fullName;

    @Column(length = 255)
    private String department;

    public Professor() {}

    public Professor(User user, String fullName, String department) {
        this.user = user;
        this.fullName = fullName;
        this.department = department;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
}
