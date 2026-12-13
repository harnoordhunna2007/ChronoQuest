/** 08-12-2026: Main story engine for three levels, room challenges, scoring, timer and save/load flow. */
import java.util.*;

/** Story game: each level contains four mixed-activity rooms and one final mystery room. */
public class Game {
    private static final int GAME_TIME_SECONDS = 180;
    private final Scanner sc;
    private final Player player;
    private final PlayerRepository repo;
    private final LevelProgress progression = new LevelProgress();
    private final List<String> clues = new ArrayList<>();
    private long deadline;
    private GameTimer gameTimer;
    private Thread timerThread;
    private boolean running = true, gameWon = false, loadedGame = false;
    private int currentRoomIndex = 0, savedRemainingSeconds = GAME_TIME_SECONDS;
    private int currentLevel = 1;
    private final List<Room> rooms = new ArrayList<>();

    public Game(Scanner sc, Player player, PlayerRepository repo) {
        this.sc=sc; this.player=player; this.repo=repo;
        currentLevel = progression.getUnlockedLevel(player.getName());
        buildLevel(currentLevel);
    }

    private void buildLevel(int level) {
        rooms.clear(); clues.clear();
        if (level == 1) {
            addRoom(1,"The Forgotten Library","A dusty library hides the first timeline clue.","THE",
                c("Riddle: I have keys but open no locks. What am I?","keyboard","You use it to type.","riddle",20),
                c("Unscramble: KCOCL","clock","It tells the time.","word",20),
                c("Complete: B_O_","BOOK","You read it.","word",20),
                c("Odd one out: book, diary, novel, hammer","hammer","The others are things you read.","logic",20));
            addRoom(2,"The Abandoned Laboratory","A machine flashes a sequence of numbers.","CLOCK",
                c("Next number: 2, 4, 8, 16, ?","32","Each number is doubled.","pattern",25),
                c("Unscramble: YEK","key","It opens a lock.","word",25),
                c("Decode: UJNF","TIME","Shift each letter one step back.","code",25),
                c("What is 9 x 7?","63","Seven groups of nine.","logic",25));
            addRoom(3,"The Silent Library","A sequence of objects is written on a torn page.","IS HIDDEN",
                c("Remember and type in order: CLOCK, KEY, BOOK","clock key book","Enter all three words in order.","memory",30),
                c("Riddle: What has one eye but cannot see?","needle","Used for sewing.","riddle",30),
                c("Find missing letters: M_ST_RY","mystery","A strange event to solve.","word",30),
                c("Next number: 3, 6, 9, 12, ?","15","Add three each time.","pattern",30));
            addRoom(4,"The Underground Bunker","The bunker door responds to evidence and reasoning.","IN THE TIME CHAMBER",
                c("A suspect says they were in the library. A book found there has their fingerprint. What should you investigate next?","verify the fingerprint","Check whether the evidence is reliable and independently verified.","detective",35),
                c("Unscramble: RYLIBRA","library","A place full of books.","word",35),
                c("Which is heavier: 1 kg of iron or 1 kg of cotton?","same","Both weigh one kilogram.","logic",35),
                c("Riddle: I move without legs and have a face. What am I?","clock","It measures time.","riddle",35));
        } else if (level == 2) {
            addRoom(1,"The Clockmaker's Workshop","The clockmaker left a more difficult set of clues.","THE CLOCKMAKER",
                c("Unscramble: NROCH O","chrono","A word relating to time.","word",30),
                c("Riddle: The more you take, the more you leave behind. What are they?","footsteps","You leave them as you walk.","riddle",30),
                c("Next number: 1, 4, 9, 16, ?","25","These are square numbers.","pattern",30),
                c("Complete: T_M_L_N_","timeline","A sequence of events in time.","word",30));
            addRoom(2,"The Secret Laboratory","A cipher protects the research notes.","BUILT THE CORE",
                c("Decode by shifting each letter back one: UJNF","time","U becomes T, J becomes I, N becomes M, F becomes E.","code",35),
                c("Next number: 2, 6, 12, 20, 30, ?","42","Add 4, 6, 8, 10, then 12.","pattern",35),
                c("Unscramble: EEVICDNE","evidence","Facts that help solve a case.","word",35),
                c("What is 15 percent of 200?","30","10% is 20 and 5% is 10.","logic",35));
            addRoom(3,"The Forgotten Archives","A memory test guards the archive.","TO CONTROL",
                c("Remember in order: GEAR, LETTER, KEY, WATCH. Type the sequence.","gear letter key watch","Keep the exact order.","memory",40),
                c("Riddle: I can be cracked, made, told and played. What am I?","joke","A joke can be cracked, made, told and played.","riddle",40),
                c("Find the odd one: 2, 3, 5, 9, 11","9","The others are prime numbers.","logic",40),
                c("Unscramble: YRSTEYM","mystery","An unexplained event.","word",40));
            addRoom(4,"The Hidden Passage","Only careful investigators can pass.","TIME",
                c("Three boxes are labelled red, blue and green. Every label is wrong. You open the box labelled red and see blue balls. What is inside the box labelled red?","blue","The red label is incorrect, and you saw blue balls.","detective",45),
                c("Next letters: A, C, F, J, O, ?","u","The gaps increase by one: +2,+3,+4,+5,+6.","pattern",45),
                c("Unscramble: TCEDEITVE","detective","A person who investigates mysteries.","word",45),
                c("What is 144 divided by 12?","12","12 times 12 is 144.","logic",45));
        } else {
            addRoom(1,"The Shattered Observatory","The timeline fragments form a difficult pattern.","THE FINAL",
                c("Next number: 1, 1, 2, 3, 5, 8, ?","13","Add the previous two numbers.","pattern",40),
                c("Unscramble: TNAEICN","ancient","Very old.","word",40),
                c("Riddle: I have cities but no houses, forests but no trees, and rivers but no water. What am I?","map","It represents places.","riddle",40),
                c("Find the missing letters: P_R_D_X","paradox","A seemingly contradictory situation.","word",40));
            addRoom(2,"The Paradox Engine","The engine tests code and deduction.","MYSTERY",
                c("Decode by shifting back one: UJNF MJOF","time line","Shift every letter one step back.","code",45),
                c("Next number: 4, 9, 19, 39, ?","79","Multiply by two and add one.","pattern",45),
                c("Unscramble: NOLIUSIL","illusion","Something that deceives the senses.","word",45),
                c("What is 25 squared?","625","25 multiplied by 25.","logic",45));
            addRoom(3,"The Lost Memory Vault","Reconstruct the final sequence.","IS INSIDE",
                c("Remember: HOURGLASS, COMPASS, CHRONO CORE, KEY. Type in order.","hourglass compass chrono core key","Four objects in their original order.","memory",50),
                c("Riddle: What disappears as soon as you say its name?","silence","Speaking breaks it.","riddle",50),
                c("Which number does not belong: 16, 25, 36, 48, 64?","48","The others are perfect squares.","logic",50),
                c("Unscramble: NTOIELVUO","evolution","Gradual development or change.","word",50));
            addRoom(4,"The Final Security Bunker","The last defence requires precise reasoning.","THE CHAMBER",
                c("A clue is true only if both statements are true: A says B is honest. B says C is dishonest. C says A and B are both dishonest. If exactly one person is honest, who is it?","c","If A and B are dishonest, C is the only honest person; the other two statements are false.","detective",55),
                c("Next number: 2, 3, 5, 8, 12, 17, ?","23","Add 1, 2, 3, 4, 5, then 6.","pattern",55),
                c("Unscramble: NIEELMIT","timeline","A sequence of events arranged by time.","word",55),
                c("What is 7 cubed?","343","7 x 7 x 7.","logic",55));
        }
    }
    private Challenge c(String q,String a,String h,String type,int points){return new Challenge(q,a,h,type,points);}
    private void addRoom(int n,String name,String desc,String clue,Challenge... cs){
        Room r=new Room(n,name,desc,clue,cs.length);
        for(Challenge ch:cs) r.addPuzzle(new Puzzle(ch.question,ch.answer,ch.hint,ch.points));
        rooms.add(r);
    }
    public void restore(int savedLevel,int roomIndex,List<String> savedClues,int remainingSeconds){
        currentLevel=Math.max(1,Math.min(3,savedLevel)); buildLevel(currentLevel);
        currentRoomIndex=Math.max(0,Math.min(4,roomIndex)); clues.clear(); clues.addAll(savedClues);
        savedRemainingSeconds=Math.max(1,remainingSeconds); loadedGame=true;
    }
    public void start(){
        System.out.println("\nWelcome, "+player.getName()+"!\nSTORY LEVEL "+currentLevel+" – "+levelName());
        System.out.println("Four rooms contain mixed puzzles and mini-challenges. Complete all four, then solve Room 5.");
        int seconds=loadedGame?savedRemainingSeconds:GAME_TIME_SECONDS;
        deadline=System.currentTimeMillis()+seconds*1000L;
        gameTimer=new GameTimer(deadline); timerThread=new Thread(gameTimer,"ChronoQuest-Timer"); timerThread.start();
        try {
            while(currentRoomIndex<4 && running && !timeUp()){
                Room room=rooms.get(currentRoomIndex);
                if(playRoom(room)) { currentRoomIndex++; player.recordEvent("Entered next room"); }
                else break;
            }
            if(running&&!timeUp()&&currentRoomIndex>=4&&clues.size()==4) playFinalRoom();
            if(timeUp()&&!gameWon) System.out.println("\nTIME UP! Save your progress and try again.");
            if(gameWon){
                repo.save(player); progression.unlockNext(player.getName(),currentLevel);
                System.out.println("\nLEVEL "+currentLevel+" COMPLETED!");
                if(currentLevel<3) System.out.println("LEVEL "+(currentLevel+1)+" IS NOW UNLOCKED!");
                else System.out.println("You completed the ChronoQuest story adventure!");
                ending();
            } else if(running) { repo.saveGame(player,currentLevel,currentRoomIndex,clues,remainingSeconds()); }
        } finally {
            if(gameTimer!=null)gameTimer.stopTimer(); if(timerThread!=null){timerThread.interrupt();try{timerThread.join();}catch(InterruptedException e){Thread.currentThread().interrupt();}}
        }
    }
    private boolean playRoom(Room room){
        System.out.println("\n================================================");
        System.out.println("LEVEL "+currentLevel+" | ROOM "+room.getNumber()+": "+room.getName());
        System.out.println(room.getDescription()); System.out.println("Complete 3 challenges to clear this room. Time: "+timeLeft());
        List<Puzzle> bank=new ArrayList<>(room.getPuzzles()); Collections.shuffle(bank);
        int solved=0;
        for(int i=0;i<3&&!timeUp()&&running;i++){
            Puzzle p=bank.get(i); int attempts=0; boolean correct=false;
            while(attempts<3&&!timeUp()&&running&&!correct){
                System.out.println("\nChallenge "+(i+1)+" of 3: "+p.getQuestion());
                System.out.println("H = hint (-3 points) | S = save and exit | X = exit"); System.out.print("Your answer: ");
                String answer;
                try { answer = readAnswer(); } catch (InvalidGameInputException ex) { System.out.println(ex.getMessage()); continue; }
                if(answer.equalsIgnoreCase("h")){System.out.println("HINT: "+p.getHint());player.addPoints(-3);player.recordEvent("Hint used");continue;}
                if(answer.equalsIgnoreCase("s")){repo.saveGame(player,currentLevel,currentRoomIndex,clues,remainingSeconds());running=false;return false;}
                if(answer.equalsIgnoreCase("x")){running=false;return false;}
                player.attempted(); attempts++;
                if(normalize(answer).equals(normalize(p.getAnswer()))){
                    correct=true;solved++;player.solved();int award=Math.max(5,p.getPoints()-(attempts-1)*5);player.addPoints(award);
                    System.out.println("Correct! +"+award+" points.");
                } else System.out.println("Not quite. "+(3-attempts)+" attempt(s) left.");
            }
            if(!correct){System.out.println("The answer was: "+p.getAnswer()+". You can continue the room challenge.");}
        }
        if(solved>=3){player.clearRoom();player.recordEvent("Room " + room.getNumber() + " cleared");String clue=room.collectClue();clues.add(clue);room.complete();
            System.out.println("\nROOM CLEARED! You found clue: ["+clue+"]");System.out.println("Next room unlocked.");return true;}
        System.out.println("Room not cleared. You need 3 correct challenges. Save and retry the room.");
        return false;
    }
    private void playFinalRoom(){
        System.out.println("\n================================================\nROOM 5: FINAL MYSTERY CHAMBER");
        System.out.println("Combine the four clues in order:");for(int i=0;i<clues.size();i++)System.out.println("Clue "+(i+1)+": "+clues.get(i));
        String answer=String.join(" ",clues);
        while(!timeUp()&&running){
            System.out.print("Where is the Chrono Core hidden? (H=hint, S=save, X=exit): ");String input;
            try { input = readAnswer(); } catch (InvalidGameInputException ex) { System.out.println(ex.getMessage()); continue; }
            if(input.equalsIgnoreCase("h")){System.out.println("Read all four clues from Room 1 to Room 4.");player.addPoints(-5);player.recordEvent("Final-room hint used");continue;}
            if(input.equalsIgnoreCase("s")){repo.saveGame(player,currentLevel,4,clues,remainingSeconds());running=false;return;}
            if(input.equalsIgnoreCase("x")){running=false;return;}
            player.attempted();if(normalize(input).equals(normalize(answer))){player.solved();player.addPoints(150);gameWon=true;System.out.println("MYSTERY SOLVED! +150 bonus points!");return;}
            System.out.println("That is not the complete message. Try again.");
        }
    }
    private String readAnswer() throws InvalidGameInputException {
        String value = sc.nextLine().trim();
        if (value.isEmpty()) throw new InvalidGameInputException("Answer cannot be empty. Please enter an answer or H/S/X.");
        return value;
    }
    private String levelName(){return currentLevel==1?"THE LOST TIMELINE":currentLevel==2?"THE CLOCKMAKER'S SECRET":"THE BROKEN TIMELINE";}
    private String normalize(String s){return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 ]"," ").trim().replaceAll("\\s+"," ");}
    private int remainingSeconds(){return (int)Math.max(0,(deadline-System.currentTimeMillis()+999)/1000);}
    private boolean timeUp(){return gameTimer!=null?gameTimer.isTimeUp():System.currentTimeMillis()>=deadline;}
    private String timeLeft(){long s=Math.max(0,(deadline-System.currentTimeMillis()+999)/1000);return String.format("%02d:%02d",s/60,s%60);}
    private void ending(){System.out.println("\n========================================");System.out.println("CHRONOQUEST – LEVEL "+currentLevel+" COMPLETE");System.out.println("Detective: "+player.getName());System.out.println("Score: "+player.getPoints());System.out.println("Challenges solved: "+player.getSolved());System.out.println("Rooms cleared this run: "+player.getRoomsCleared());System.out.println("========================================");}
    private static class Challenge{String question,answer,hint,type;int points;Challenge(String q,String a,String h,String t,int p){question=q;answer=a;hint=h;type=t;points=p;}}
}
