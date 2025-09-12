package diplomatiki.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ThesisForm {

    // Βασικά πεδία
    private Integer studentId;
    private Integer topicId;
    private String status;
    private List<Integer> memberIds = new ArrayList<>();

    // ΑΠ ΓΣ (π.χ. "123/2025")
    private String apGs;

    // Ακύρωση ανάθεσης
    private Integer cancelGsNumber;
    private Integer cancelGsYear;
    private String cancelReason;

    // Περάτωση
    private BigDecimal grade;     // 0..10
    private String nemertesUrl;   // http(s)://...

    public Integer getStudentId() { return studentId; }
    public void setStudentId(Integer studentId) { this.studentId = studentId; }

    public Integer getTopicId() { return topicId; }
    public void setTopicId(Integer topicId) { this.topicId = topicId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public List<Integer> getMemberIds() { return memberIds; }
    public void setMemberIds(List<Integer> memberIds) {
        this.memberIds = (memberIds != null ? memberIds : new ArrayList<>());
    }

    public String getApGs() { return apGs; }
    public void setApGs(String apGs) { this.apGs = apGs; }

    public Integer getCancelGsNumber() { return cancelGsNumber; }
    public void setCancelGsNumber(Integer cancelGsNumber) { this.cancelGsNumber = cancelGsNumber; }

    public Integer getCancelGsYear() { return cancelGsYear; }
    public void setCancelGsYear(Integer cancelGsYear) { this.cancelGsYear = cancelGsYear; }

    public String getCancelReason() { return cancelReason; }
    public void setCancelReason(String cancelReason) {
        // default αν σταλεί κενό
        this.cancelReason = (cancelReason == null || cancelReason.isBlank())
                ? "κατόπιν αίτησης φοιτητή/τριας"
                : cancelReason;
    }

    public BigDecimal getGrade() { return grade; }
    public void setGrade(BigDecimal grade) { this.grade = grade; }

    public String getNemertesUrl() { return nemertesUrl; }
    public void setNemertesUrl(String nemertesUrl) { this.nemertesUrl = nemertesUrl; }
}
