package service;

/**
 * POLYMORPHISM through INHERITANCE: same algorithm, age-specific thresholds
 * (children have higher resting HR, elderly patients need earlier warnings).
 */
public class AgeAwareTriageEngine extends PredictiveTriageEngine {
    private final int age;

    public AgeAwareTriageEngine(int age) {
        super(critHighFor(age), critLowFor(age), 90, warnHighFor(age), warnLowFor(age), 94, 35);
        this.age = age;
    }

    private static int critHighFor(int age) { return age <= 12 ? 160 : (age >= 60 ? 120 : 130); }
    private static int critLowFor(int age)  { return age <= 12 ? 60  : (age >= 60 ? 50  : 45); }
    private static int warnHighFor(int age) { return age <= 12 ? 130 : (age >= 60 ? 95  : 100); }
    private static int warnLowFor(int age)  { return age <= 12 ? 75  : (age >= 60 ? 58  : 55); }

    @Override
    public String getName() { return "Age-aware (age " + age + ")"; }
}
