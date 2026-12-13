/** 08-12-2026: Generic reusable container, bounded type parameter and wildcard examples. */
import java.util.*;

/** A type-safe container used by report generation. */
public class GenericBox<T> {
    private T value;
    public GenericBox(T value) { this.value = value; }
    public T get() { return value; }
    public void set(T value) { this.value = value; }

    public static <T extends Comparable<? super T>> T greater(T first, T second) {
        return first.compareTo(second) >= 0 ? first : second;
    }

    /** Upper-bounded wildcard: accepts Number and all Number subtypes. */
    public static double sumNumbers(List<? extends Number> numbers) {
        double total = 0;
        for (Number number : numbers) total += number.doubleValue();
        return total;
    }

    /** Lower-bounded wildcard: accepts a destination of Number or its supertypes. */
    public static void copyNumbers(List<? extends Number> source, List<? super Number> destination) {
        for (Number number : source) destination.add(number);
    }

    public static <T> List<T> asList(T value) {
        List<T> result = new ArrayList<>();
        result.add(value);
        return result;
    }
}