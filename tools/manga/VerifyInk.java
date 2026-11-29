import com.bladecoder.ink.runtime.Story;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Executes each installed branch on the Java runtime used by Android. */
class VerifyInk {
    public static void main(String[] paths) throws Exception {
        var durations = new long[paths.length * 2 * 50];
        int measurement = 0;
        for (String input : paths) {
            var path = Path.of(input);
            String source = Files.readString(path);
            for (int route = 0; route < 2; route++) {
                for (int run = 0; run < 60; run++) {
                    long start = System.nanoTime();
                    var story = new Story(source);
                    var frames = new ArrayList<String>();
                    while (story.canContinue() || !story.getCurrentChoices().isEmpty()) {
                        if (story.canContinue()) frames.add(story.Continue().trim());
                        else story.chooseChoiceIndex(route);
                    }
                    long elapsed = System.nanoTime() - start;
                    var expected = List.of("PANEL inicio", "PANEL borrador",
                        route == 0 ? "PANEL consulta" : "PANEL reparacion", "PANEL cierre");
                    if (!frames.equals(expected)) throw new IllegalStateException(frames.toString());
                    if (run >= 10) durations[measurement++] = elapsed;
                }
                System.out.printf("%s ruta %d PASS%n", path.getParent().getFileName(), route + 1);
            }
        }
        Arrays.sort(durations);
        System.out.printf(Locale.ROOT, "n=%d mediana=%.3f ms p95=%.3f ms%n", measurement,
            durations[measurement / 2] / 1e6, durations[(measurement * 95 - 1) / 100] / 1e6);
    }
}
