package codewriter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringWriter;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class CodeWriterTest {

    private static String generate(Consumer<CodeWriter> actions) {
        StringWriter sw = new StringWriter();
        CodeWriter cw = new CodeWriter(sw);
        cw.setFileName("Foo");
        actions.accept(cw);
        return sw.toString();
    }

    private static String lines(String... lines) {
        return String.join("\n", lines) + "\n";
    }

    @Test
    void pushConstant() {
        assertEquals(lines("// push constant 17", "@17", "D=A", "@SP", "A=M", "M=D", "@SP", "M=M+1"),
                generate(cw -> cw.writePush("constant", 17)));
    }

    @Test
    void addDesempilhaYESomaEmX() {
        assertEquals(lines("// add", "@SP", "AM=M-1", "D=M", "A=A-1", "M=D+M"),
                generate(cw -> cw.writeArithmetic("add")));
    }

    @Test
    void subMantemAOrdemDosOperandos() {
        assertTrue(generate(cw -> cw.writeArithmetic("sub")).contains("M=M-D"));
    }

    @Test
    void negENotSaoUnarios() {
        assertEquals(lines("// neg", "@SP", "A=M-1", "M=-M"), generate(cw -> cw.writeArithmetic("neg")));
        assertEquals(lines("// not", "@SP", "A=M-1", "M=!M"), generate(cw -> cw.writeArithmetic("not")));
    }

    @Test
    void comparacoesUsamRotulosUnicos() {
        String asm = generate(cw -> {
            cw.writeArithmetic("eq");
            cw.writeArithmetic("eq");
            cw.writeArithmetic("lt");
        });
        assertTrue(asm.contains("(TRUE_EQ_0)") && asm.contains("(END_EQ_0)"));
        assertTrue(asm.contains("(TRUE_EQ_1)") && asm.contains("(END_EQ_1)"));
        assertTrue(asm.contains("(TRUE_LT_2)") && asm.contains("D;JLT"));
    }

    @Test
    void comandoAritmeticoInvalido() {
        assertThrows(IllegalArgumentException.class, () -> generate(cw -> cw.writeArithmetic("mul")));
    }

    @Test
    void pushLocalCalculaEnderecoPelaBase() {
        assertTrue(generate(cw -> cw.writePush("local", 2))
                .contains(lines("@2", "D=A", "@LCL", "A=D+M", "D=M")));
        assertTrue(generate(cw -> cw.writePush("that", 5)).contains("@THAT"));
    }

    @Test
    void popLocalGuardaOEnderecoEmR13() {
        assertEquals(lines("// pop argument 1", "@1", "D=A", "@ARG", "D=D+M", "@R13", "M=D",
                        "@SP", "AM=M-1", "D=M", "@R13", "A=M", "M=D"),
                generate(cw -> cw.writePop("argument", 1)));
    }

    @Test
    void tempEPointerUsamEnderecosFixos() {
        assertTrue(generate(cw -> cw.writePush("temp", 6)).contains("@11"));
        assertTrue(generate(cw -> cw.writePop("pointer", 0)).contains("@THIS"));
        assertTrue(generate(cw -> cw.writePop("pointer", 1)).contains("@THAT"));
    }

    @Test
    void staticUsaONomeDoArquivo() {
        assertTrue(generate(cw -> cw.writePush("static", 3)).contains("@Foo.3"));
        assertTrue(generate(cw -> cw.writePop("static", 8)).contains("@Foo.8"));
    }

    @Test
    void rejeitaSegmentosEIndicesInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> generate(cw -> cw.writePush("temp", 8)));
        assertThrows(IllegalArgumentException.class, () -> generate(cw -> cw.writePush("pointer", 2)));
        assertThrows(IllegalArgumentException.class, () -> generate(cw -> cw.writePop("constant", 1)));
        assertThrows(IllegalArgumentException.class, () -> generate(cw -> cw.writePush("heap", 1)));
    }
}