/** 08-12-2026: Abstract challenge model shared by concrete puzzle types. */
/** Abstract parent class: common state shared by different challenge types. */
public abstract class GameChallenge implements Hintable {
    private final String question;
    private final String answer;
    private final String hint;
    private final int points;

    protected GameChallenge(String question, String answer, String hint, int points) {
        this.question = question;
        this.answer = answer;
        this.hint = hint;
        this.points = points;
    }
    public String getQuestion() { return question; }
    public String getAnswer() { return answer; }
    @Override public String getHint() { return hint; }
    public int getPoints() { return points; }
    public abstract String getChallengeCategory();
}
