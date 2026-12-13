/** 08-12-2026: Concrete puzzle class demonstrating inheritance and interface implementation. */
/** Concrete challenge type. Inheritance + interface implementation are used here. */
public class Puzzle extends GameChallenge {
    public Puzzle(String q, String a, String h, int p) { super(q, a, h, p); }
    @Override public String getChallengeCategory() { return "Puzzle / Mini-challenge"; }
}
