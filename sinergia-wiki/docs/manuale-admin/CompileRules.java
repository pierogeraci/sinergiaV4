import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.codehaus.janino.SimpleCompiler;

/** Solo cook e verifica firme; nessuna regola viene istanziata o invocata. */
public final class CompileRules {
    public static void main(String[] args) throws Exception {
        for (String filename : args) {
            String code = Files.readString(Path.of(filename), StandardCharsets.UTF_8);
            String name = Path.of(filename).getFileName().toString().replace(".java", "");
            SimpleCompiler compiler = new SimpleCompiler();
            compiler.cook(code);
            Class<?> rule = compiler.getClassLoader().loadClass(name);
            rule.getDeclaredConstructor();
            rule.getMethod("run", Map.class);
            System.out.println("COMPILED " + name);
        }
    }
}