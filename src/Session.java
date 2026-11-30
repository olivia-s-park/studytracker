// holds the info for one study session
// each one is a line in Sessions.csv like: Calc,2026-11-29,45
public class Session {
    String course;
    String date;   // saved as text like 2026-11-29 (LocalDate.parse can read it back)
    int minutes;

    public Session(String course, String date, int minutes) {
        this.course = course;
        this.date = date;
        this.minutes = minutes;
    }
}
