import java.util.*;

/** Helper used by the three choice-based games: holds options, the correct one and removed ones. */
public final class ChoiceSet {
    private final List<String> labels;
    private final int correct;
    private final Set<Integer> removed = new TreeSet<>();

    public ChoiceSet(List<String> labels, int correct) {
        this.labels = new ArrayList<>(labels);
        this.correct = correct;
    }

    public int size() { return labels.size(); }
    public String labelOf(int id) { return labels.get(id); }
    public String correctLabel() { return labels.get(correct); }

    public boolean isCorrect(String idText) {
        int id;
        try { id = Integer.parseInt(idText.trim()); }
        catch (Exception e) { throw new IllegalArgumentException("Choose an answer first."); }
        if (id < 0 || id >= labels.size() || removed.contains(id)) throw new IllegalArgumentException("That option is not available.");
        return id == correct;
    }

    /** Removes up to 'count' wrong options but always leaves at least one wrong option. */
    public List<Integer> removeWrong(int count, Random rng) {
        List<Integer> wrong = new ArrayList<>();
        for (int i = 0; i < labels.size(); i++) if (i != correct && !removed.contains(i)) wrong.add(i);
        int allowed = Math.min(count, wrong.size() - 1);
        if (allowed < 1) throw new IllegalArgumentException("Only two options are left, so nothing more can be removed.");
        Collections.shuffle(wrong, rng);
        List<Integer> gone = new ArrayList<>(wrong.subList(0, allowed));
        removed.addAll(gone);
        return gone;
    }

    public List<Map<String, Object>> payload() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (int i = 0; i < labels.size(); i++) out.add(Json.map("id", i, "text", labels.get(i)));
        return out;
    }
}
