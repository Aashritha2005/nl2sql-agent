package com.aashritha.nl2sql.model;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Offline stand-in for a language model. It is a keyword lookup, not AI: it exists so the
 * app and its test suite can run end to end with no model installed, no API key and no cost.
 * Active when nl2sql.model=stub. Real questions need nl2sql.model=ollama.
 */
@Component
@ConditionalOnProperty(name = "nl2sql.model", havingValue = "stub")
public class RuleBasedSqlModelClient implements SqlModelClient {

    private static final Map<String, String> RULES = new LinkedHashMap<>();

    static {
        // Order matters: the first rule whose keywords appear in the question wins, so the
        // specific phrasings come before the general ones.
        RULES.put("enrolled in each course",
                "SELECT c.code, c.title, COUNT(e.id) AS enrolled FROM courses c "
                        + "LEFT JOIN enrollments e ON e.course_id = c.id GROUP BY c.id ORDER BY enrolled DESC");
        RULES.put("most enrolled", "SELECT c.code, c.title, COUNT(e.id) AS enrolled FROM courses c "
                + "JOIN enrollments e ON e.course_id = c.id GROUP BY c.id ORDER BY enrolled DESC LIMIT 3");
        RULES.put("students per department",
                "SELECT d.name AS department, COUNT(s.id) AS students FROM departments d "
                        + "LEFT JOIN students s ON s.department_id = d.id GROUP BY d.name ORDER BY students DESC");
        RULES.put("students in each department",
                "SELECT d.name AS department, COUNT(s.id) AS students FROM departments d "
                        + "LEFT JOIN students s ON s.department_id = d.id GROUP BY d.name ORDER BY students DESC");
        RULES.put("above 90", "SELECT s.roll_no, s.name, c.code, e.marks FROM enrollments e "
                + "JOIN students s ON s.id = e.student_id JOIN courses c ON c.id = e.course_id "
                + "WHERE e.marks > 90 ORDER BY e.marks DESC");
        RULES.put("below 40", "SELECT s.roll_no, s.name, c.code, e.marks FROM enrollments e "
                + "JOIN students s ON s.id = e.student_id JOIN courses c ON c.id = e.course_id "
                + "WHERE e.marks < 40 ORDER BY e.marks");
        RULES.put("average marks", "SELECT c.code, c.title, ROUND(AVG(e.marks), 1) AS average_marks "
                + "FROM enrollments e JOIN courses c ON c.id = e.course_id GROUP BY c.id ORDER BY average_marks DESC");
        RULES.put("grade distribution", "SELECT grade, COUNT(*) AS students FROM enrollments GROUP BY grade ORDER BY grade");
        RULES.put("instructors", "SELECT d.name AS department, i.name AS instructor FROM instructors i "
                + "JOIN departments d ON d.id = i.department_id ORDER BY d.name, i.name");
        RULES.put("from hyderabad", "SELECT roll_no, name, city FROM students WHERE city = 'Hyderabad' ORDER BY name");
        RULES.put("top 5", "SELECT roll_no, name, cgpa FROM students ORDER BY cgpa DESC LIMIT 5");
        RULES.put("highest cgpa", "SELECT roll_no, name, cgpa FROM students ORDER BY cgpa DESC LIMIT 1");
        RULES.put("average cgpa", "SELECT ROUND(AVG(cgpa), 2) AS average_cgpa FROM students");
        RULES.put("how many enrollments", "SELECT COUNT(*) AS enrollment_count FROM enrollments");
        RULES.put("how many courses", "SELECT COUNT(*) AS course_count FROM courses");
        RULES.put("how many students", "SELECT COUNT(*) AS student_count FROM students");
    }

    @Override
    public String generateSql(String question, String schema) {
        String q = question == null ? "" : question.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, String> rule : RULES.entrySet()) {
            if (q.contains(rule.getKey())) {
                return rule.getValue();
            }
        }
        throw new ModelUnavailableException(
                "The offline stub only answers a few demo questions. Run the app with "
                        + "--nl2sql.model=ollama to ask real questions.");
    }

    @Override
    public String name() {
        return "stub";
    }
}
