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
    private int comparisonCount = 0;
    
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
            case "eq" -> comparison("EQ", "JEQ");
            case "gt" -> comparison("GT", "JGT");
            case "lt" -> comparison("LT", "JLT");

            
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
    
    /** eq/gt/lt: empilha -1 (verdadeiro) ou 0 (falso), com rótulos únicos por comparação. */
    private void comparison(String name, String jump) {
        int n = comparisonCount++;
        String isTrue = "TRUE_" + name + "_" + n;
        String end = "END_" + name + "_" + n;
        emit("@SP", "AM=M-1", "D=M", "A=A-1", "D=M-D",   // D = x - y
                "@" + isTrue, "D;" + jump,                // se a condição vale, salta
                "@SP", "A=M-1", "M=0",                    // falso
                "@" + end, "0;JMP",
                "(" + isTrue + ")",
                "@SP", "A=M-1", "M=-1",                   // verdadeiro
                "(" + end + ")");
    }
}