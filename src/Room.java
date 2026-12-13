/** 08-12-2026: Room model holding challenge collections and clue progression. */
import java.util.*;
public class Room {
    private final int number, required;
    private final String name, description, clue;
    private final List<Puzzle> puzzles=new ArrayList<>();
    private final Set<Integer> used=new HashSet<>();
    private boolean clueCollected=false, completed=false;
    public Room(int n,String name,String desc,String clue,int required){
        this.number=n;this.name=name;this.description=desc;this.clue=clue;this.required=required;
    }
    public void addPuzzle(Puzzle p){puzzles.add(p);}
    public int getNumber(){return number;}
    public String getName(){return name;}
    public String getDescription(){return description;}
    public int getRequired(){return required;}
    public int getSolved(){return used.size();}
    public List<Puzzle> getPuzzles(){return new ArrayList<>(puzzles);}
    public boolean isCompleted(){return completed;}
    public void complete(){completed=true;}
    public boolean hasClue(){return clueCollected;}
    public String collectClue(){clueCollected=true;return clue;}
    public Puzzle nextPuzzle(){
        if(used.size()==puzzles.size()) used.clear();
        List<Integer> choices=new ArrayList<>();
        for(int i=0;i<puzzles.size();i++) if(!used.contains(i)) choices.add(i);
        int chosen=choices.get(new Random().nextInt(choices.size()));
        used.add(chosen);
        return puzzles.get(chosen);
    }
}
