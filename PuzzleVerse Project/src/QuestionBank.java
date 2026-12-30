import java.util.*;
public class QuestionBank {
    private final Map<String,List<Question>> bank=new HashMap<>();
    public QuestionBank(){
        add("English","Easy","Choose the synonym of 'rapid'.","quick","quick|slow|weak|late","Rapid means fast or quick.");
        add("English","Easy","Choose the correct plural of 'child'.","children","childs|childes|children|childrens","The plural form is children.");
        add("English","Easy","Which word is an adjective?","bright","run|bright|quickly|beauty","Bright describes a noun.");
        add("English","Easy","Choose the antonym of 'ancient'.","modern","old|historic|modern|past","Modern is the opposite of ancient.");
        add("English","Easy","Select the correctly spelled word.","necessary","neccessary|necessary|necesary|nessesary","Necessary has one c and double s.");
        add("Mathematics","Easy","What is 15% of 200?","30","20|25|30|35","0.15 × 200 = 30.");
        add("Mathematics","Easy","Solve: 12 × 8.","96","86|92|96|108","12 multiplied by 8 is 96.");
        add("Mathematics","Easy","What is the square root of 169?","13","11|12|13|14","13 × 13 = 169.");
        add("Mathematics","Easy","If x + 7 = 19, what is x?","12","10|11|12|13","Subtract 7 from both sides.");
        add("Mathematics","Easy","What is the perimeter of a square with side 6 cm?","24","12|18|24|36","Perimeter = 4 × side.");
        add("IQ & Logic","Easy","Complete the sequence: 2, 4, 8, 16, __.","32","24|28|32|36","Each number is doubled.");
        add("IQ & Logic","Easy","Which item does not belong: triangle, square, circle, carrot?","carrot","triangle|square|circle|carrot","Carrot is not a geometric shape.");
        add("IQ & Logic","Easy","If all roses are flowers, which statement must be true?","All roses are flowers","All flowers are roses|All roses are flowers|No roses are flowers|Roses are trees","This repeats the given condition.");
        add("IQ & Logic","Easy","A clock shows 3:00. What is the angle between its hands?","90 degrees","45 degrees|60 degrees|90 degrees|180 degrees","At 3:00 the hands form a right angle.");
        add("IQ & Logic","Easy","Find the next letter: A, C, E, G, __.","I","H|I|J|K","The sequence skips one letter each time.");
        add("General Knowledge","Easy","Which planet is known as the Red Planet?","Mars","Venus|Mars|Jupiter|Mercury","Iron oxide gives Mars its reddish appearance.");
        add("General Knowledge","Easy","What is the largest ocean on Earth?","Pacific Ocean","Atlantic Ocean|Indian Ocean|Pacific Ocean|Arctic Ocean","The Pacific is the largest ocean.");
        add("General Knowledge","Easy","Which gas do plants absorb during photosynthesis?","Carbon dioxide","Oxygen|Nitrogen|Carbon dioxide|Hydrogen","Plants use carbon dioxide and release oxygen.");
        add("General Knowledge","Easy","What is the capital of Japan?","Tokyo","Seoul|Beijing|Tokyo|Bangkok","Tokyo is Japan's capital.");
        add("General Knowledge","Easy","How many sides does a hexagon have?","6","5|6|7|8","A hexagon has six sides.");
        String[] cats={"English","Mathematics","IQ & Logic","General Knowledge"};
        String[] diffs={"Easy","Medium","Hard","Super Hard"};
        // Deterministic extension creates 50 numbered, stable question slots per category/difficulty.
        // Curated seed questions above are supplemented with category-specific reasoning challenges.
        for(String c:cats) for(String d:diffs){
            List<Question> list=bank.computeIfAbsent(c+"|"+d,k->new ArrayList<>());
            int seed=list.size();
            for(int i=seed;i<50;i++) list.add(generated(c,d,i+1));
        }
    }
    private void add(String c,String d,String p,String a,String o,String e){bank.computeIfAbsent(c+"|"+d,k->new ArrayList<>()).add(new Question(c,d,p,a,o,e));}
    // word | synonym | antonym  (English levels pick a word and ask for either)
    private static final String[] WORDS = {
        "meticulous|careful|careless","ambiguous|vague|clear","benevolent|kind|cruel","candid|frank|deceptive","diligent|hardworking|lazy",
        "eloquent|articulate|inarticulate","frugal|thrifty|wasteful","gregarious|sociable|reserved","hostile|unfriendly|friendly","inevitable|unavoidable|avoidable",
        "lucid|understandable|confusing","mundane|ordinary|extraordinary","obsolete|outdated|current","pragmatic|practical|idealistic","resilient|tough|fragile",
        "scarce|rare|abundant","tedious|boring|exciting","transparent|see-through|opaque","volatile|unstable|stable","zealous|enthusiastic|apathetic",
        "abundant|plentiful|scarce","arrogant|conceited|humble","brief|short|lengthy","conceal|hide|reveal","diminish|reduce|increase",
        "expand|enlarge|shrink","fragile|delicate|sturdy","genuine|authentic|fake","hinder|obstruct|assist","modest|unassuming|boastful"};

    // question | answer | wrong | wrong | wrong
    private static final String[] GK = {
        "Which planet is closest to the Sun?|Mercury|Venus|Mars|Earth","What is the capital of Australia?|Canberra|Sydney|Melbourne|Perth",
        "Who wrote the play 'Romeo and Juliet'?|William Shakespeare|Charles Dickens|Jane Austen|Mark Twain","What is the chemical symbol for gold?|Au|Ag|Gd|Go",
        "Which is the longest river in Pakistan?|Indus|Jhelum|Ravi|Chenab","In which year did Pakistan gain independence?|1947|1945|1950|1956",
        "Who is known as the founder of Pakistan?|Muhammad Ali Jinnah|Allama Iqbal|Liaquat Ali Khan|Sir Syed Ahmad Khan","Which is the largest continent by area?|Asia|Africa|Europe|Antarctica",
        "What is the hardest natural substance?|Diamond|Gold|Iron|Quartz","Which gas makes up most of Earth's atmosphere?|Nitrogen|Oxygen|Carbon dioxide|Argon",
        "What is the smallest prime number?|2|0|1|3","Who painted the Mona Lisa?|Leonardo da Vinci|Pablo Picasso|Vincent van Gogh|Michelangelo",
        "Which organ pumps blood around the body?|Heart|Liver|Lungs|Kidney","What is the currency of Japan?|Yen|Won|Yuan|Ringgit",
        "Which country has the largest population?|India|United States|Indonesia|Brazil","Which mountain is highest above sea level?|Mount Everest|K2|Kangchenjunga|Kilimanjaro",
        "At sea level, water boils at how many degrees Celsius?|100|90|110|120","Which ocean lies between Africa and Australia?|Indian Ocean|Atlantic Ocean|Pacific Ocean|Arctic Ocean",
        "Who is said to have discovered gravity after watching an apple fall?|Isaac Newton|Albert Einstein|Galileo Galilei|Nikola Tesla","How many continents are there?|7|5|6|8",
        "What is the largest mammal?|Blue whale|African elephant|Giraffe|Hippopotamus","Which vitamin does sunlight help the body make?|Vitamin D|Vitamin C|Vitamin A|Vitamin B12",
        "What is the capital of Canada?|Ottawa|Toronto|Vancouver|Montreal","Which planet is famous for its rings?|Saturn|Jupiter|Mars|Neptune",
        "What does CPU stand for?|Central Processing Unit|Computer Personal Unit|Central Program Utility|Control Processing Update","Which language has the most native speakers?|Mandarin Chinese|English|Spanish|Hindi",
        "Who invented the telephone?|Alexander Graham Bell|Thomas Edison|Nikola Tesla|Guglielmo Marconi","What is the capital of Egypt?|Cairo|Alexandria|Giza|Luxor",
        "Which part of the cell contains DNA?|Nucleus|Ribosome|Mitochondrion|Cell wall","What is the largest hot desert in the world?|Sahara|Gobi|Arabian|Kalahari",
        "Which metal is liquid at room temperature?|Mercury|Iron|Copper|Aluminium","How many players does a cricket team field?|11|9|10|12",
        "Which country gave the Statue of Liberty to the USA?|France|England|Spain|Italy","What is the SI unit of force?|Newton|Joule|Pascal|Watt",
        "Who was the first person to walk on the Moon?|Neil Armstrong|Buzz Aldrin|Yuri Gagarin|Michael Collins","What is the capital city of Pakistan?|Islamabad|Karachi|Lahore|Peshawar",
        "What is H2O commonly called?|Water|Hydrogen peroxide|Salt|Ammonia","Which planet is called the Morning Star?|Venus|Mars|Mercury|Jupiter",
        "Water freezes at how many degrees Fahrenheit?|32|0|100|212","Which scientist developed the theory of relativity?|Albert Einstein|Isaac Newton|Niels Bohr|Stephen Hawking",
        "Which is the largest country by area?|Russia|Canada|China|United States","Which blood cells carry oxygen?|Red blood cells|White blood cells|Platelets|Plasma",
        "In which country is the Great Wall located?|China|India|Japan|Mongolia","What does HTML stand for?|HyperText Markup Language|HighText Machine Language|Hyperlink Text Mode Logic|Home Tool Markup Language",
        "What is the main language of Brazil?|Portuguese|Spanish|English|French","Which element has atomic number 1?|Hydrogen|Helium|Oxygen|Carbon",
        "Which planet is known as the Blue Planet?|Earth|Neptune|Uranus|Venus","Which river flows through Egypt?|Nile|Amazon|Danube|Euphrates",
        "What is the square root of 144?|12|14|16|10","Which instrument has 88 keys?|Piano|Guitar|Violin|Flute"};

    private Question generated(String c,String d,int n){
        int di=List.of("Easy","Medium","Hard","Super Hard").indexOf(d);
        if(c.equals("Mathematics")){
            int a=11+n*(d.equals("Easy")?1:3), b=7+(n%9);
            if(d.equals("Easy"))return new Question(c,d,"Calculate "+a+" + "+b+".",String.valueOf(a+b),(a+b-2)+"|"+(a+b)+"|"+(a+b+3)+"|"+(a+b+5),"Add the two numbers.");
            if(d.equals("Medium"))return new Question(c,d,"Solve for x: "+a+"x = "+(a* b)+".",String.valueOf(b),(b-2)+"|"+(b-1)+"|"+b+"|"+(b+2),"Divide both sides by the coefficient.");
            if(d.equals("Hard"))return new Question(c,d,"Evaluate ("+a+" × "+b+") − "+a+".",String.valueOf(a*b-a),(a*b)+"|"+(a*b-a)+"|"+(a*b+a)+"|"+(a+b),"Multiply first, then subtract.");
            int p=2+n%4,q=n+5,x=2+n%5,r=p*x*x+q;
            return new Question(c,d,"Let f(x) = "+p+"x² + "+q+". Evaluate f("+x+").",String.valueOf(r),(r-x)+"|"+r+"|"+(r+p)+"|"+(p*x+q),"Substitute x = "+x+": "+p+"×"+(x*x)+" + "+q+" = "+r+".");
        }
        if(c.equals("English")){
            int k=n-1+di*7, w=k%WORDS.length;
            boolean antonym=((k/WORDS.length)+di)%2==1;
            String[] e=WORDS[w].split("\\|");
            String right=antonym?e[2]:e[1];
            List<String> pool=new ArrayList<>();
            for(int i=0;i<WORDS.length;i++){ if(i==w)continue; String[] o=WORDS[i].split("\\|"); String t=antonym?o[2]:o[1]; if(!t.equals(right)&&!t.equals(e[1])&&!t.equals(e[2])&&!pool.contains(t))pool.add(t); }
            Collections.shuffle(pool,new Random(31L*n+di));
            String prompt=antonym?"Choose the antonym (opposite) of '"+e[0]+"'.":"Choose the closest meaning of '"+e[0]+"'.";
            return new Question(c,d,prompt,right,right+"|"+pool.get(0)+"|"+pool.get(1)+"|"+pool.get(2),"'"+e[0]+"' means "+e[1]+"; its opposite is "+e[2]+".");
        }
        if(c.equals("IQ & Logic")){
            int[] t=new int[5];String rule;int ans;
            if(di==0){int s=2+n,st=2+n%4;for(int i=0;i<5;i++)t[i]=s+i*st;rule="Add "+st+" each time.";}
            else if(di==1){int s=n+1,r=2+n%2;t[0]=s;for(int i=1;i<5;i++)t[i]=t[i-1]*r;rule="Multiply by "+r+" each time.";}
            else if(di==2){int s=n,a=2+n%4,b=5+n%3;t[0]=s;for(int i=1;i<5;i++)t[i]=t[i-1]+(i%2==1?a:b);rule="Add "+a+" then "+b+", alternately.";}
            else{t[0]=n;t[1]=n+2;for(int i=2;i<5;i++)t[i]=t[i-1]+t[i-2];rule="Each term is the sum of the two terms before it.";}
            ans=di==0?t[4]+(2+n%4):di==1?t[4]*(2+n%2):di==2?t[4]+(4%2==0?(5+n%3):0):t[4]+t[3];
            if(di==2) ans=t[4]+(2+n%4);   // step 5 is an odd step, so it adds a
            return new Question(c,d,"Find the next number: "+t[0]+", "+t[1]+", "+t[2]+", "+t[3]+", "+t[4]+", __.",String.valueOf(ans),(ans-2)+"|"+ans+"|"+(ans+3)+"|"+(ans+7),rule);
        }
        String[] g=GK[(n-1+di*13)%GK.length].split("\\|");
        return new Question(c,d,g[0],g[1],g[1]+"|"+g[2]+"|"+g[3]+"|"+g[4],"The correct answer is "+g[1]+".");
    }
    public Question get(String c,String d,int level){List<Question> l=bank.get(c+"|"+d);if(l==null||level<1||level>50)throw new IllegalArgumentException("Invalid level.");return l.get(level-1);}
}
