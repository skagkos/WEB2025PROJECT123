package diplomatiki.entity;

public enum Role {
    student,
    professor,
    secretary;

    public String authority() {
        return "ROLE_" + this.name().toUpperCase();
    }
}
