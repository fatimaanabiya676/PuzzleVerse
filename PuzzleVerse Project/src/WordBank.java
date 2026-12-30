import java.util.*;

/** Crossword vocabulary: WORD|clue. Java picks different words for every level. */
public final class WordBank {
    private static final String[] RAW = {
        "JAVA|Programming language used to build this project", "CLASS|Blueprint used to create objects", "OBJECT|An instance of a class",
        "METHOD|A function that belongs to a class", "ARRAY|Fixed-size collection of elements", "STRING|A sequence of characters",
        "LOOP|Repeats a block of code", "SERVER|Computer that delivers web pages", "BROWSER|Software used to view websites",
        "PYTHON|Snake-named programming language", "ALGORITHM|Step-by-step procedure to solve a problem", "VARIABLE|Named storage for a value",
        "COMPILER|Translates source code into machine code", "DATABASE|Organised collection of data", "NETWORK|Connected group of computers",
        "BINARY|Base-2 number system", "PIXEL|Smallest dot on a screen", "KEYBOARD|Input device with many keys", "MONITOR|Computer screen",
        "ATOM|Smallest unit of an element", "PLANET|Earth is one", "GRAVITY|Force that pulls objects towards Earth", "OXYGEN|Gas we need to breathe",
        "CARBON|Element with symbol C", "NEURON|Nerve cell", "ENERGY|Capacity to do work", "PHOTON|Particle of light", "MAGNET|Attracts iron",
        "VOLCANO|Mountain that erupts lava", "GALAXY|The Milky Way is one", "ORBIT|Path around a planet or star", "CELL|Basic unit of life",
        "PROTON|Positive particle in the nucleus", "ENZYME|Biological catalyst", "CLIMATE|Long-term weather pattern", "OCEAN|Huge body of salt water",
        "DESERT|Very dry region", "GLACIER|Slow-moving river of ice", "ECLIPSE|When the Moon blocks the Sun", "ANGLE|Formed where two lines meet",
        "RADIUS|Distance from a circle's centre to its edge", "PRIME|Number with exactly two factors", "FRACTION|Part of a whole", "MEDIAN|Middle value of sorted data",
        "SQUARE|Four equal sides and four right angles", "TRIANGLE|Shape with three sides", "INTEGER|Whole number, positive or negative", "VECTOR|Has magnitude and direction",
        "MATRIX|Rectangular array of numbers", "EQUATION|Statement that two expressions are equal", "PRODUCT|Result of multiplication", "DECIMAL|Number written with a point",
        "GRAPH|Visual plot of data", "SYNONYM|Word with a similar meaning", "ANTONYM|Word with the opposite meaning", "VERB|Action word", "NOUN|Name of a person, place or thing",
        "ADJECTIVE|Word that describes a noun", "ESSAY|Short piece of formal writing", "POEM|Verse written in lines", "GRAMMAR|Rules of a language", "PHRASE|Group of words without a full clause",
        "SENTENCE|Complete thought made of words", "PARAGRAPH|Group of related sentences", "METAPHOR|Comparison without using like or as", "NARRATIVE|A story",
        "LIBRARY|Place to borrow books", "AUTHOR|Writer of a book", "VOCABULARY|All the words a person knows", "SPELLING|Correct order of letters in a word",
        "TENSE|Shows the time of a verb", "PRONOUN|Word that replaces a noun", "ALPHABET|Letters from A to Z", "PAKISTAN|Country whose capital is Islamabad",
        "KARACHI|Largest city of Pakistan", "INDUS|River that flows through Sindh", "TOKYO|Capital of Japan", "EUROPE|Continent that contains France and Germany",
        "AFRICA|Continent with the Sahara", "EQUATOR|Imaginary line at 0 degrees latitude", "CAPITAL|City where a government sits", "MUSEUM|Place that displays historical objects",
        "ECONOMY|System of production and trade", "DEMOCRACY|Rule by the people", "CONTINENT|Very large landmass", "HISTORY|Study of the past",
        "MONSOON|Seasonal rainy wind", "COMPASS|Shows direction", "PASSPORT|Document needed to travel abroad", "CURRENCY|Money used in a country",
        "PYRAMID|Ancient Egyptian tomb", "UNIVERSITY|Place of higher education", "INTERNET|Global network of networks", "SOFTWARE|Programs that run on a computer",
        "PROCESSOR|The brain of a computer", "ENCRYPT|Scramble data so it stays secret", "PASSWORD|Secret word used to log in", "WEBSITE|Collection of web pages",
        "PHYSICS|Science of matter and energy", "CHEMISTRY|Science of substances and reactions", "BIOLOGY|Science of living things", "GEOGRAPHY|Study of Earth and its places",
        "SCIENCE|Systematic study of the natural world", "STUDENT|Person who learns at school", "TEACHER|Person who instructs students", "EXAMINATION|Formal test of knowledge",
        "MOUNTAIN|Very high natural hill", "RIVER|Flowing body of fresh water", "FOREST|Large area full of trees", "ISLAND|Land surrounded by water"
    };

    private WordBank() { }

    /** Each entry is {WORD, clue}. */
    public static List<String[]> entries() {
        List<String[]> list = new ArrayList<>();
        for (String s : RAW) list.add(s.split("\\|", 2));
        return list;
    }
}
