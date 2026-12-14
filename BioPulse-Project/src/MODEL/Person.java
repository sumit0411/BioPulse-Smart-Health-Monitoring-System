package model;

import java.io.Serializable;

/**
 * Abstraction & Encapsulation Base Class
 * Represents common attributes of any person in the BioPulse ecosystem.
 */
public abstract class Person implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String id;
    private String name;
    private int age;

    public Person(String id, String name, int age) {
        this.id = id;
        this.name = name;
        this.age = age;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }

    public abstract String getSummary();
}
