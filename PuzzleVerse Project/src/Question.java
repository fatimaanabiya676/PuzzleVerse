public class Question {
    private final String category,difficulty,prompt,answer,options,explanation;
    public Question(String c,String d,String p,String a,String o,String e){category=c;difficulty=d;prompt=p;answer=a;options=o;explanation=e;}
    public String getCategory(){return category;} public String getDifficulty(){return difficulty;}
    public String getPrompt(){return prompt;} public String getAnswer(){return answer;}
    public String getOptions(){return options;} public String getExplanation(){return explanation;}
}
