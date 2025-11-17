import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class Main {
    public static void main(String[] args) throws Exception {
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
        System.out.print("Введите полный путь к .java файлу: ");
        String fullPath = br.readLine().trim();
        File javaFile = new File(fullPath);
        if (!javaFile.exists() || !javaFile.isFile()) {
            System.out.println("Файл не найден: " + javaFile.getAbsolutePath());
            return;
        }
        File dir = javaFile.getParentFile();
        String code = Files.readString(javaFile.toPath());
        PlaceholderStrings ph = extractStrings(code);
        code = ph.placeholderCode;
        code = removeComments(code);
        code = minify(code);
        String oldClassName = findClassName(code);
        String newClassName = "A" + UUID.randomUUID().toString().replace("-", "").substring(0, 6);
        code = renameClassAndConstructors(code, oldClassName, newClassName);
        code = obfuscateVariables(code);
        code = restoreStrings(code, ph.strings);
        Path newFilePath = javaFile.toPath().resolveSibling(newClassName + ".java");
        Files.writeString(newFilePath, code);
        System.out.println("Готово! Обфусцированный файл: " + newFilePath);
    }
    private static String removeComments(String code) {
        String block = "/\\*(?:.|[\\r\\n])*?\\*/";
        String line = "//.*";
        return code.replaceAll(block, "").replaceAll(line, "");
    }
    private static String minify(String code) {
        code = code.replaceAll("\\s+", " ");
        code = code.replaceAll("\\s*([{}();=,+\\-*/])\\s*", "$1");
        return code.trim();
    }
    private static String findClassName(String code) {
        Matcher m = Pattern.compile("class\\s+([A-Za-z_][A-Za-z0-9_]*)").matcher(code);
        if (m.find()) return m.group(1);
        throw new RuntimeException("Имя класса не найдено");
    }
    private static String renameClassAndConstructors(String code, String oldName, String newName) {
        return code.replaceAll("\\b" + oldName + "\\b", newName);
    }
    private static String obfuscateVariables(String code) {
        Set<String> ids = new LinkedHashSet<>();
        Matcher m = Pattern.compile("(?:int|double|float|long|String|char|boolean|var)\\s+([a-zA-Z_][a-zA-Z0-9_]*)")
                .matcher(code);
        while (m.find()) ids.add(m.group(1));
        List<String> repl = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            if (i < 26) repl.add("" + (char) ('a' + i));
            else repl.add("a" + (char) ('a' + (i - 26)));
        }
        int idx = 0;
        for (String id : ids) {
            code = code.replaceAll("\\b" + id + "\\b", repl.get(idx++));
        }
        return code;
    }
    private static class PlaceholderStrings {
        String placeholderCode;
        List<String> strings;
        PlaceholderStrings(String code, List<String> strings) {
            this.placeholderCode = code;
            this.strings = strings;
        }
    }
    private static PlaceholderStrings extractStrings(String code) {
        List<String> strings = new ArrayList<>();
        Matcher m = Pattern.compile("\"(\\\\.|[^\"\\\\])*\"|'(\\\\.|[^'\\\\])+'").matcher(code);
        StringBuffer out = new StringBuffer();
        int i = 0;
        while (m.find()) {
            strings.add(m.group());
            m.appendReplacement(out, "__STR" + i + "__");
            i++;
        }
        m.appendTail(out);
        return new PlaceholderStrings(out.toString(), strings);
    }
    private static String restoreStrings(String code, List<String> strings) {
        for (int i = 0; i < strings.size(); i++) {
            code = code.replace("__STR" + i + "__", strings.get(i));
        }
        return code;
    }
}