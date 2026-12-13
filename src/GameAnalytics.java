/** 08-12-2026: Collections, functional interfaces, lambdas and Stream-based player analytics. */
import java.util.*;
import java.util.function.*;
import java.util.stream.Collectors;
import java.util.DoubleSummaryStatistics;

/** Generates reports from the player's actual activity history. */
public class GameAnalytics {
    public static <T> List<T> takeFirst(List<T> values, int maximum) {
        return values.stream().limit(Math.max(0, maximum)).collect(Collectors.toList());
    }

    /** Generic method with a bounded type parameter. */
    public static <T extends Comparable<? super T>> T minimum(List<T> values) {
        return values.stream().min(Comparator.naturalOrder()).orElse(null);
    }

    public static String buildReport(Player player) {
        List<String> events = new ArrayList<>(player.getEvents());
        LinkedList<String> recentEvents = new LinkedList<>(events);

        Set<String> unique = new HashSet<>(events);
        LinkedHashSet<String> orderedUnique = new LinkedHashSet<>(events);
        TreeSet<String> sortedUnique = new TreeSet<>(events);

        Map<String, Integer> counts = new HashMap<>();
        Map<String, Integer> insertionOrder = new LinkedHashMap<>();
        Map<String, Integer> sortedCounts = new TreeMap<>();
        for (String event : events) {
            counts.put(event, counts.getOrDefault(event, 0) + 1);
            insertionOrder.put(event, insertionOrder.getOrDefault(event, 0) + 1);
            sortedCounts.put(event, sortedCounts.getOrDefault(event, 0) + 1);
        }

        Deque<String> activityDeque = new ArrayDeque<>(recentEvents);
        Queue<String> activityQueue = new ArrayDeque<>(events);
        PriorityQueue<String> priority = new PriorityQueue<>(
                Comparator.comparingInt(String::length).reversed());
        priority.addAll(unique);

        // Functional interfaces used on the real player activity records.
        Predicate<String> isSolvedEvent = event -> event.toLowerCase(Locale.ROOT).contains("solved");
        Function<String, String> toUpper = String::toUpperCase;
        Consumer<String> reportLine = System.out::println;
        Supplier<Double> accuracySupplier = () -> player.getAttempts() == 0
                ? 0.0 : player.getSolved() * 100.0 / player.getAttempts();

        List<String> upperEvents = events.stream().map(toUpper).collect(Collectors.toList());
        List<String> solvedEventsList = events.stream().filter(isSolvedEvent).collect(Collectors.toList());
        Set<String> distinctEvents = events.stream().collect(Collectors.toSet());
        String joinedEvents = events.stream().limit(5).collect(Collectors.joining(" | "));
        Map<Boolean, List<String>> solvedPartition = events.stream()
                .collect(Collectors.partitioningBy(isSolvedEvent));
        Map<String, Long> groupedCounts = events.stream()
                .collect(Collectors.groupingBy(e -> e, TreeMap::new, Collectors.counting()));
        DoubleSummaryStatistics labelStats = events.stream()
                .mapToDouble(String::length).summaryStatistics();

        String firstEvent = events.stream().findFirst().orElse("No activity yet");
        String shortestEvent = events.stream().min(Comparator.comparingInt(String::length)).orElse("N/A");
        String longestEvent = events.stream().max(Comparator.comparingInt(String::length)).orElse("N/A");
        boolean hasRoomClear = events.stream().anyMatch(e -> e.equals("Room cleared") || e.contains("cleared"));
        int reducedCharacters = events.stream().map(String::length).reduce(0, Integer::sum);

        List<String> sortedForReport = new ArrayList<>(events);
        Collections.sort(sortedForReport);
        Collections.reverse(sortedForReport);
        int solvedCount = (int) events.stream().filter(isSolvedEvent).count();

        StringBuilder out = new StringBuilder();
        out.append("\n========== CHRONOQUEST PERFORMANCE REPORT ==========\n");
        out.append("Detective: ").append(player.getName()).append('\n');
        out.append("Score: ").append(Integer.valueOf(player.getPoints())).append('\n');
        out.append("Generic bounded helper (max score vs 0): ")
                .append(GenericBox.greater(Integer.valueOf(player.getPoints()), Integer.valueOf(0))).append('\n');
        List<Number> copiedNumbers = new ArrayList<>();
        GenericBox.copyNumbers(Arrays.<Number>asList(player.getPoints(), player.getSolved()), copiedNumbers);
        out.append("Generic wildcard number sum: ")
                .append(GenericBox.sumNumbers(copiedNumbers)).append('\n');
        out.append("Generic method/diamond sample: ")
                .append(new GenericBox<>(GenericBox.asList(player.getName())).get()).append('\n');
        out.append("Solved: ").append(player.getSolved()).append(" / Attempts: ").append(player.getAttempts()).append('\n');
        out.append(String.format(Locale.ROOT, "Accuracy: %.2f%%%n", accuracySupplier.get()));
        out.append("Unique activity types: ").append(unique.size()).append('\n');
        out.append("Activity counts (groupingBy/counting): ").append(groupedCounts).append('\n');
        out.append("Distinct/sorted activities: ")
                .append(events.stream().distinct().sorted().collect(Collectors.toList())).append('\n');
        out.append("Solved activity count (filter/count): ").append(solvedCount).append('\n');
        out.append("Partitioned solved/other: ").append(solvedPartition).append('\n');
        out.append("Mapped uppercase activity sample: ").append(takeFirst(upperEvents, 5)).append('\n');
        out.append("Stream skip(1) sample: ").append(events.stream().skip(1).limit(3).collect(Collectors.toList())).append('\n');
        out.append("Collectors.toSet size: ").append(distinctEvents.size())
                .append(" | joining sample: ").append(joinedEvents).append('\n');
        out.append("First activity (findFirst): ").append(firstEvent).append('\n');
        out.append("Shortest/longest activity: ").append(shortestEvent).append(" / ").append(longestEvent).append('\n');
        out.append("Any room cleared? ").append(hasRoomClear).append('\n');
        out.append("Reduced total label characters: ").append(reducedCharacters).append('\n');
        out.append("Label length summary: ").append(labelStats).append('\n');
        out.append("Latest activity (Deque): ").append(activityDeque.peekLast()).append('\n');
        out.append("Next activity (Queue): ").append(activityQueue.peek()).append('\n');
        out.append("Longest activity label (PriorityQueue): ").append(priority.peek()).append('\n');
        out.append("Collections — ArrayList: ").append(events.size()).append(", LinkedList: ").append(recentEvents.size())
                .append(", HashSet: ").append(unique.size()).append(", LinkedHashSet: ").append(orderedUnique.size())
                .append(", TreeSet: ").append(sortedUnique.size()).append('\n');
        out.append("Maps — HashMap: ").append(counts).append(" | LinkedHashMap: ").append(insertionOrder)
                .append(" | TreeMap: ").append(sortedCounts).append('\n');
        out.append("Iterator traversal: ");
        Iterator<String> iterator = recentEvents.iterator();
        while (iterator.hasNext()) out.append(iterator.next()).append("; ");
        out.append("\nListIterator reverse traversal: ");
        ListIterator<String> listIterator = events.listIterator(events.size());
        while (listIterator.hasPrevious()) out.append(listIterator.previous()).append("; ");
        out.append("\nComparator sorted by label length: ")
                .append(events.stream().sorted(Comparator.comparingInt(String::length)
                        .thenComparing(Comparator.naturalOrder())).collect(Collectors.toList()));
        out.append("\nComparable: Player sorts by descending score; Collections.sort/reverse and Comparator are used.\n");
        reportLine.accept("[ANALYTICS] Report generated from " + events.size() + " recorded events.");
        GenericBox<String> reusableReport = new GenericBox<>(out.toString());
        return reusableReport.get();
    }
}