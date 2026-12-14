package model;

import java.io.Serializable;

/**
 * ABSTRACTION + ENCAPSULATION:
 * Abstract base class for every human actor in BioPulse (patient, guardian).
 * Fields are private and validated in the constructor/setters.
 */
public abstract class Person implements Serializable {
    private static final long serialVersionUID = 2L;

    private final String id;
    private String name;
    private int age;

    protected Person(String id, String name, int age) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("ID must not be empty");
        }
        this.id = id.trim();
        setName(name);
        setAge(age);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public int getAge() { return age; }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name must not be empty");
        }
        this.name = name.trim();
    }

    public void setAge(int age) {
        if (age < 0 || age > 120) {
            throw new IllegalArgumentException("Age must be between 0 and 120");
        }
        this.age = age;
    }

    /** Role label shown in the UI (implemented differently by each subclass). */
    public abstract String getRole();

    /** One-line description (polymorphic). */
    public abstract String getSummary();

    @Override
    public String toString() { return getSummary(); }
}
