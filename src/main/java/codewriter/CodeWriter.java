package codewriter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Traduz comandos VM para Assembly Hack. */
public class CodeWriter implements AutoCloseable {

    private final Writer out;
    private String fileName = "";

    public CodeWriter(Path file) throws IOException {
        this(Files.newBufferedWriter(file, StandardCharsets.UTF_8));
    }

    public CodeWriter(Writer out) {
        this.out = out;
    }

    /** Nome do .vm corrente (sem extensão); será usado nos símbolos static. */
    public void setFileName(String name) {
        this.fileName = name;
    }

    public void writeArithmetic(String command) {
        emit("// " + command);               // o comando VM vira comentário no .asm
        switch (command) {
            case "add" -> binary("M=D+M");
            case "sub" -> binary("M=M-D");   // x - y: x está embaixo, y (em D) no topo
            case "and" -> binary("M=D&M");
            case "or"  -> binary("M=D|M");
            case "neg" -> unary("M=-M");
            case "not" -> unary("M=!M");
            default -> throw new IllegalArgumentException("comando aritmético inválido: " + command);
        }
    }

    public void writePush(String segment, int index) {
        emit("// push " + segment + " " + index);
        switch (segment) {
            case "constant" -> emit("@" + index, "D=A");   // D = o próprio índice
            default -> throw new IllegalArgumentException("segmento inválido: " + segment);
        }
        pushD();
    }

    @Override
    public void close() throws IOException {
        out.close();
    }

    // ---------------------------------------------------------- auxiliares

    /** Desempilha y em D, e aplica a operação sobre x (que fica no lugar do resultado). */
    private void binary(String operation) {
        emit("@SP", "AM=M-1", "D=M", "A=A-1", operation);
    }

    /** Aplica a operação direto no topo da pilha. */
    private void unary(String operation) {
        emit("@SP", "A=M-1", operation);
    }

    /** Empilha o valor de D. */
    private void pushD() {
        emit("@SP", "A=M", "M=D", "@SP", "M=M+1");
    }

    private void emit(String... lines) {
        try {
            for (String line : lines) {
                out.write(line);
                out.write('\n');
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}