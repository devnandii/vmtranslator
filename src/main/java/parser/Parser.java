package parser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;

/** Lê um arquivo .vm e entrega um comando por vez. */
public class Parser {

    private static final Set<String> ARITHMETIC =
            Set.of("add", "sub", "neg", "eq", "gt", "lt", "and", "or", "not");

    private final List<String[]> commands = new ArrayList<>();
    private int index = -1;
    private String[] current;

    public Parser(Path file) throws IOException {
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            int comment = line.indexOf("//");
            if (comment >= 0) {
                line = line.substring(0, comment);   // remove o comentário
            }
            line = line.trim();                      // remove espaços nas pontas
            if (!line.isEmpty()) {
                commands.add(line.split("\\s+"));    // "push local 2" -> ["push","local","2"]
            }
        }
    }

    public boolean hasMoreCommands() {
        return index + 1 < commands.size();
    }

    public void advance() {
        if (!hasMoreCommands()) {
            throw new NoSuchElementException("não há mais comandos");
        }
        index++;
        current = commands.get(index);
    }

    public CommandType commandType() {
        String name = current[0];
        if (ARITHMETIC.contains(name)) {
            return CommandType.C_ARITHMETIC;
        }
        if (name.equals("push")) {
            return CommandType.C_PUSH;
        }
        if (name.equals("pop")) {
            return CommandType.C_POP;
        }
         if (name.equals("label")) {
            return CommandType.C_LABEL;
        }
        if (name.equals("goto")) {
            return CommandType.C_GOTO;
        }
        if (name.equals("if-goto")) {
            return CommandType.C_IF;
        }
        if (name.equals("function")) {
            return CommandType.C_FUNCTION;
        }
        if (name.equals("call")) {
            return CommandType.C_CALL;
        }
        if (name.equals("return")) {
            return CommandType.C_RETURN;
        }
        throw new IllegalArgumentException("comando desconhecido: " + name);
    }

    /** Aritmético: o próprio comando (add). Push/pop: o segmento (local). */
   public String arg1() {
        CommandType type = commandType();
        if (type == CommandType.C_RETURN) {
            throw new IllegalStateException("arg1() não se aplica a return");
        }
        if (type == CommandType.C_ARITHMETIC) {
            return current[0];
        }
        return current[1];
    }

    /** Índice inteiro; só para push e pop. */
    public int arg2() {
        return Integer.parseInt(current[2]);
    }
}