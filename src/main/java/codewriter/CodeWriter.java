package codewriter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;


/** Traduz comandos VM para Assembly Hack. */
public class CodeWriter implements AutoCloseable {
    private static final Map<String, String> BASE =
        Map.of("local", "LCL", "argument", "ARG", "this", "THIS", "that", "THAT");

    private final Writer out;
    private String fileName = "";
    private int comparisonCount = 0;
    private String currentFunction = "";
    private int callCount = 0;
    
    public CodeWriter(Path file) throws IOException {
        this(Files.newBufferedWriter(file, StandardCharsets.UTF_8));
    }

    public CodeWriter(Writer out) {
        this.out = out;
    }

    /** Nome do .vm corrente (sem extensão); será usado nos símbolos static. */
    public void setFileName(String name) {
        this.fileName = name;
        this.currentFunction = "";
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
        case "constant" -> {
            checkIndex(segment, index, 32767);
            emit("@" + index, "D=A");
        }
        case "local", "argument", "this", "that" -> {
            checkIndex(segment, index, 32767);
            emit("@" + index, "D=A", "@" + BASE.get(segment), "A=D+M", "D=M");   // D = RAM[base + i]
        }
        case "temp" -> {
            checkIndex(segment, index, 7);
            emit("@" + (5 + index), "D=M");
        }
        case "pointer" -> emit("@" + pointerSymbol(index), "D=M");
        case "static" -> {
            checkIndex(segment, index, 32767);
            emit("@" + fileName + "." + index, "D=M");
        }
        default -> throw new IllegalArgumentException("segmento inválido: " + segment);
    }
    pushD();
    }

    public void writePop(String segment, int index) {
    emit("// pop " + segment + " " + index);
    switch (segment) {
        case "local", "argument", "this", "that" -> {
            checkIndex(segment, index, 32767);
            // calcula o endereço de destino e guarda em R13 antes de desempilhar
            emit("@" + index, "D=A", "@" + BASE.get(segment), "D=D+M", "@R13", "M=D");
            popD();
            emit("@R13", "A=M", "M=D");
        }
        case "temp" -> {
            checkIndex(segment, index, 7);
            popD();
            emit("@" + (5 + index), "M=D");
        }
        case "pointer" -> {
            String symbol = pointerSymbol(index);
            popD();
            emit("@" + symbol, "M=D");
        }
        case "static" -> {
            checkIndex(segment, index, 32767);
            popD();
            emit("@" + fileName + "." + index, "M=D");
        }
        default -> throw new IllegalArgumentException("segmento inválido para pop: " + segment);
    }
    }

    public void writeLabel(String label) {
        emit("// label " + label, "(" + scopedLabel(label) + ")");
    }

    public void writeGoto(String label) {
        emit("// goto " + label, "@" + scopedLabel(label), "0;JMP");
    }

    public void writeIf(String label) {
        emit("// if-goto " + label);
        popD();                                           // D = condição desempilhada
        emit("@" + scopedLabel(label), "D;JNE");          // salta se for diferente de 0
    }

    public void writeFunction(String name, int nVars) { 
        checkIndex("function", nVars, 32767); 
        currentFunction = name; 
        emit("// function " + name + " " + nVars, "(" + name + ")"); 
        if (nVars > 0) {
            // zera as nVars variáveis locais a partir de SP e avança SP de uma vez 
            emit("@SP", "A=M"); 
            for (int i = 0; i < nVars; i++) { 
                emit("M=0", "A=A+1"); 
            } emit("D=A", "@SP", "M=D");
        }
    }

    public void writeCall(String name, int nArgs) {
        writeCallFrom(currentScope(), name, nArgs);
    }

    public void writeReturn() {
        emit("// return",
                "@LCL", "D=M", "@R13", "M=D", // endFrame = LCL
                "@5", "A=D-A", "D=M", "@R14", "M=D"); // retAddr = *(endFrame - 5)
        popD();
        emit("@ARG", "A=M", "M=D", // *ARG = pop()
                "@ARG", "D=M+1", "@SP", "M=D"); // SP = ARG + 1
        for (String segment : new String[] {"THAT", "THIS", "ARG", "LCL"}) {
            emit("@R13", "AM=M-1", "D=M", "@" + segment, "M=D"); // restaura o chamador
        }
        emit("@R14", "A=M", "0;JMP"); // goto retAddr
    }

    /** Bootstrap: SP = 256 e call Sys.init 0. */
    public void writeInit() {
        emit("// bootstrap", "@256", "D=A", "@SP", "M=D");
        writeCallFrom("Bootstrap", "Sys.init", 0);
    }

    private void writeCallFrom(String caller, String name, int nArgs) {
        checkIndex("call", nArgs, 32767 - 5);
        String returnLabel = caller + "$ret." + callCount++;
        emit("// call " + name + " " + nArgs, "@" + returnLabel, "D=A");
        pushD(); // push retAddr
        for (String segment : new String[] {"LCL", "ARG", "THIS", "THAT"}) {
            emit("@" + segment, "D=M");
            pushD(); // salva o estado do chamador
        }
        emit("@SP", "D=M", "@" + (5 + nArgs), "D=D-A", "@ARG", "M=D", // ARG = SP - 5 - nArgs
                "@SP", "D=M", "@LCL", "M=D", // LCL = SP
                "@" + name, "0;JMP", // goto f
                "(" + returnLabel + ")");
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

        /** Desempilha para D. */
    private void popD() {
        emit("@SP", "AM=M-1", "D=M");
    }

    private static String pointerSymbol(int index) {
        return switch (index) {
            case 0 -> "THIS";
            case 1 -> "THAT";
            default -> throw new IllegalArgumentException("pointer aceita apenas 0 ou 1, mas recebeu " + index);
        };
    }

    private static void checkIndex(String segment, int index, int max) {
        if (index < 0 || index > max) {
            throw new IllegalArgumentException(
                    "índice " + index + " fora do intervalo 0.." + max + " para '" + segment + "'");
        }
    }

    private String currentScope() {
        return currentFunction.isEmpty() ? fileName : currentFunction;
    }

    /** Rótulo no formato função$rótulo (fora de função, usa o nome do arquivo). */
    private String scopedLabel(String label) {
        return currentScope() + "$" + label;
    }
}