package model;

/**
 * INHERITANCE: a second Person subtype - the guardian/doctor who receives SOS alerts.
 */
public class Guardian extends Person {
    private static final long serialVersionUID = 2L;
    private String phone;
    private String relation;

    public Guardian(String id, String name, int age, String phone, String relation) {
        super(id, name, age);
        setPhone(phone);
        this.relation = (relation == null || relation.trim().isEmpty()) ? "Guardian" : relation.trim();
    }

    public String getPhone() { return phone; }
    public String getRelation() { return relation; }

    public void setPhone(String phone) {
        if (phone == null || !phone.trim().matches("\\+?[0-9 \\-]{6,20}")) {
            throw new IllegalArgumentException("Phone number must contain 6-20 digits (e.g. +8801700000000)");
        }
        this.phone = phone.trim();
    }

    public void setRelation(String relation) {
        if (relation != null && !relation.trim().isEmpty()) this.relation = relation.trim();
    }

    @Override
    public String getRole() { return relation; }

    @Override
    public String getSummary() {
        return String.format("%s (%s) - %s", getName(), relation, phone);
    }
}
