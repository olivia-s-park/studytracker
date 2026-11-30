import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

// tests for the parts that don't need keyboard input
public class StudyTrackerTest {

    // junit makes a temp folder so the tests don't mess with my real Courses.txt / Sessions.csv
    @TempDir
    File folder;

    @Test
    void testGetMonday() {
        // Nov 29 2026 is a sunday
        assertEquals(LocalDate.of(2026, 11, 23), StudyTracker.getMonday(LocalDate.of(2026, 11, 29)));
        assertEquals(LocalDate.of(2026, 11, 23), StudyTracker.getMonday(LocalDate.of(2026, 11, 23)));
    }

    @Test
    void testWeeklyTotals() {
        ArrayList<String> courses = new ArrayList<String>();
        courses.add("Calc");
        courses.add("Physics");
        courses.add("History");

        ArrayList<Session> sessions = new ArrayList<Session>();
        sessions.add(new Session("Calc", "2026-11-23", 60));
        sessions.add(new Session("Calc", "2026-11-25", 30));
        sessions.add(new Session("Physics", "2026-11-29", 45));
        sessions.add(new Session("Calc", "2026-11-22", 120));   // last week
        sessions.add(new Session("Physics", "2026-11-30", 50)); // next week

        // nov 26 is a thursday, so the week is nov 23 - nov 29
        int[] totals = StudyTracker.weeklyTotals(courses, sessions, LocalDate.of(2026, 11, 26));

        // calc = 60 + 30, physics = 45, history never studied

        assertEquals(90, totals[0]);
        assertEquals(45, totals[1]);
        assertEquals(0, totals[2]);
    }

    @Test
    void testSaveAndLoadCourses() {
        String file = new File(folder, "Courses.txt").getPath();

        ArrayList<String> courses = new ArrayList<String>();
        courses.add("Calc");
        courses.add("Physics");
        StudyTracker.saveCourses(courses, file);

        // load it back and make sure nothing got lost
        ArrayList<String> loaded = StudyTracker.loadCourses(file);
        assertEquals(2, loaded.size());
        assertEquals("Physics", loaded.get(1));
        assertTrue(StudyTracker.hasCourse(loaded, "calc"));
        assertFalse(StudyTracker.hasCourse(loaded, "Biology"));
    }

    @Test
    void testSaveAndLoadSessions() {
        String file = new File(folder, "Sessions.csv").getPath();
        assertEquals(0, StudyTracker.loadSessions(file).size()); // file doesn't exist yet so should be empty

        StudyTracker.saveSession("Calc", "2026-11-23", 60, file);
        StudyTracker.saveSession("Physics", "2026-11-24", 25, file);

        ArrayList<Session> loaded = StudyTracker.loadSessions(file);
        assertEquals(2, loaded.size());
        assertEquals("Physics", loaded.get(1).course);
        assertEquals(25, loaded.get(1).minutes);
    }
}
