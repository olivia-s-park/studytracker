import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Scanner;

/*
 * StudyTracker.java
 * Keeps track of how long I study for each class and prints a weekly report
 * so I can see if I'm ignoring a class or spending way too long on one.
 *
 */

public class StudyTracker {

    // file names (they get made in the folder you run the program from)
    static final String COURSES_FILE = "Courses.txt";
    static final String SESSIONS_FILE = "Sessions.csv";

    public static void main(String[] args) {
        Scanner input = new Scanner(System.in);
        boolean running = true;

        System.out.println("=== Study Tracker ===");

        // main menu, keeps looping until the user picks 0
        while (running) {
            System.out.println();
            System.out.println("1. Start a session");
            System.out.println("2. Add class");
            System.out.println("3. Delete class");
            System.out.println("4. Weekly report");
            System.out.println("5. Last week's report");
            System.out.println("0. Quit");
            System.out.print("Choose: ");

            String choice = input.nextLine();

            if (choice.equals("1")) {
                startSession(input);
            } else if (choice.equals("2")) {
                addClass(input);
            } else if (choice.equals("3")) {
                deleteClass(input);
            } else if (choice.equals("4")) {
                printReport(LocalDate.now());
            } else if (choice.equals("5")) {
                // any day from last week works, getMonday() figures out the rest
                printReport(LocalDate.now().minusDays(7));
            } else if (choice.equals("0")) {
                System.out.println("Bye!");
                running = false;
            } else {
                System.out.println("Wrong input, try again.");
            }
        }
        input.close();
    }


    // lets the user pick a class, then times them until they press Enter
    public static void startSession(Scanner input) {
        ArrayList<String> courses = loadCourses(COURSES_FILE);
        if (courses.size() == 0) {
            System.out.println("You have no classes. Add one first.");
            return;
        }

        // show the classes as a numbered list (starting at 1 not 0)
        for (int i = 0; i < courses.size(); i++) {
            System.out.println((i + 1) + ". " + courses.get(i));
        }
        System.out.print("Pick a class number: ");
        String answer = input.nextLine();

        // check that they actually typed a number
        int num;
        try {
            num = Integer.parseInt(answer);
        } catch (NumberFormatException e) {
            System.out.println("That is not a number.");
            return;
        }
        if (num < 1 || num > courses.size()) {
            System.out.println("There is no class with that number.");
            return;
        }
        String course = courses.get(num - 1); // -1 because the list starts at 0

        // timer: save the time now, wait for Enter, then save the time again
        long startTime = System.currentTimeMillis();
        System.out.println("Timer started for " + course + ". Press Enter to stop.");
        input.nextLine();
        long endTime = System.currentTimeMillis();

        // milliseconds -> seconds -> minutes
        int minutes = (int) ((endTime - startTime) / 1000 / 60);
        if (minutes < 1) {
            // don't want a bunch of 0 minute sessions in the file
            System.out.println("That was less than a minute so it was not saved.");
            return;
        }

        saveSession(course, LocalDate.now().toString(), minutes, SESSIONS_FILE);
        System.out.println("Saved " + minutes + " minutes for " + course + ".");
    }

    public static void addClass(Scanner input) {
        System.out.print("Name of the class: ");
        String name = input.nextLine().trim();
        name = name.replace(",", ""); // commas would break the csv file

        if (name.equals("")) {
            System.out.println("Name can't be empty.");
            return;
        }

        // no duplicates (Calc and calc count as the same class)
        ArrayList<String> courses = loadCourses(COURSES_FILE);
        if (hasCourse(courses, name)) {
            System.out.println("That class is already in the list.");
            return;
        }
        courses.add(name);
        saveCourses(courses, COURSES_FILE);
        System.out.println("Added " + name + ".");
    }

    // removes a class from Courses.txt
    // NOTE: old sessions for that class are still in Sessions.csv, they just won't show in the report
    public static void deleteClass(Scanner input) {
        ArrayList<String> courses = loadCourses(COURSES_FILE);
        System.out.print("Name of the class to delete: ");
        String name = input.nextLine().trim();

        boolean found = false;
        for (int i = 0; i < courses.size(); i++) {
            if (courses.get(i).equalsIgnoreCase(name)) {
                courses.remove(i);
                found = true;
                break; // stop looping since we already removed it
            }
        }

        if (found) {
            saveCourses(courses, COURSES_FILE); // rewrite the whole file without that class
            System.out.println("Deleted " + name + ".");
        } else {
            System.out.println("Could not find that class.");
        }
    }

    // prints how much time went to each class in the week that "day" is in
    public static void printReport(LocalDate day) {
        ArrayList<String> courses = loadCourses(COURSES_FILE);
        ArrayList<Session> sessions = loadSessions(SESSIONS_FILE);

        if (courses.size() == 0) {
            System.out.println("You have no classes yet.");
            return;
        }

        LocalDate monday = getMonday(day);
        int[] totals = weeklyTotals(courses, sessions, day);

        // add everything up so we can do percentages
        int allMinutes = 0;
        for (int i = 0; i < totals.length; i++) {
            allMinutes = allMinutes + totals[i];
        }

        System.out.println();
        System.out.println("Weekly report: " + monday + " to " + monday.plusDays(6));
        System.out.println("-----------------------------------");
        for (int i = 0; i < courses.size(); i++) {
            int percent = 0;
            if (allMinutes > 0) { // so we don't divide by 0
                percent = totals[i] * 100 / allMinutes;
            }
            // minutes / 60 = hours, minutes % 60 = leftover minutes
            System.out.println(courses.get(i) + ": " + (totals[i] / 60) + "h " + (totals[i] % 60) + "m (" + percent + "%)");
        }
        System.out.println("-----------------------------------");
        System.out.println("Total: " + (allMinutes / 60) + "h " + (allMinutes % 60) + "m");

        // this is the whole point of the app lol, warn me if I skipped a class
        for (int i = 0; i < courses.size(); i++) {
            if (totals[i] == 0) {
                System.out.println("Warning: you did not study " + courses.get(i) + " this week!");
            }
        }
    }


    // finds the monday of the week that "day" is in
    public static LocalDate getMonday(LocalDate day) {
        int daysSinceMonday = day.getDayOfWeek().getValue() - 1; // monday = 1, sunday = 7
        return day.minusDays(daysSinceMonday);
    }

    // minutes for each course in the week of day
    // totals[i] goes with courses.get(i)
    public static int[] weeklyTotals(ArrayList<String> courses, ArrayList<Session> sessions, LocalDate day) {
        int[] totals = new int[courses.size()]; // java fills this with 0s already
        LocalDate monday = getMonday(day);
        LocalDate nextMonday = monday.plusDays(7);

        for (int i = 0; i < sessions.size(); i++) {
            Session s = sessions.get(i);
            LocalDate date = LocalDate.parse(s.date);

            // only count it if it's between monday and sunday (inclusive)
            if (!date.isBefore(monday) && date.isBefore(nextMonday)) {
                // find which class this session belongs to and add the minutes
                for (int j = 0; j < courses.size(); j++) {
                    if (courses.get(j).equalsIgnoreCase(s.course)) {
                        totals[j] = totals[j] + s.minutes;
                    }
                }
            }
        }
        return totals;
    }

    // true if the class is already in the list (ignores upper/lower case)
    public static boolean hasCourse(ArrayList<String> courses, String name) {
        for (int i = 0; i < courses.size(); i++) {
            if (courses.get(i).equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }


    // reads Courses.txt into a list, skips blank lines
    public static ArrayList<String> loadCourses(String fileName) {
        ArrayList<String> courses = new ArrayList<String>();
        try {
            Scanner reader = new Scanner(new File(fileName));
            while (reader.hasNextLine()) {
                String line = reader.nextLine().trim();
                if (!line.equals("")) {
                    courses.add(line);
                }
            }
            reader.close();
        } catch (FileNotFoundException e) {
            // no file yet (first time running), just return the empty list
        }
        return courses;
    }

    // overwrites Courses.txt with whatever is in the list
    public static void saveCourses(ArrayList<String> courses, String fileName) {
        try {
            FileWriter writer = new FileWriter(fileName);
            for (int i = 0; i < courses.size(); i++) {
                writer.write(courses.get(i) + "\n");
            }
            writer.close();
        } catch (IOException e) {
            System.out.println("Error saving classes: " + e.getMessage());
        }
    }

    // adds one line to the end of Sessions.csv
    public static void saveSession(String course, String date, int minutes, String fileName) {
        try {
            FileWriter writer = new FileWriter(fileName, true); // true = add to the end instead of overwriting
            writer.write(course + "," + date + "," + minutes + "\n");
            writer.close();
        } catch (IOException e) {
            System.out.println("Error saving session: " + e.getMessage());
        }
    }

    // reads every session from Sessions.csv
    public static ArrayList<Session> loadSessions(String fileName) {
        ArrayList<Session> sessions = new ArrayList<Session>();
        try {
            Scanner reader = new Scanner(new File(fileName));
            while (reader.hasNextLine()) {
                String line = reader.nextLine();
                String[] parts = line.split(","); // parts[0] = course, parts[1] = date, parts[2] = minutes
                if (parts.length == 3) {
                    try {
                        LocalDate.parse(parts[1]); // make sure the date is ok
                        int minutes = Integer.parseInt(parts[2].trim());
                        sessions.add(new Session(parts[0], parts[1], minutes));
                    } catch (Exception e) {
                        // skip broken lines (like if I edited the file by hand and messed it up)
                    }
                }
            }
            reader.close();
        } catch (FileNotFoundException e) {
            // no sessions yet
        }
        return sessions;
    }
}
