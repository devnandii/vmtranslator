package codewriter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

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

    @Test
    void rotulosSaoPrefixadosPelaFuncaoCorrente() {
        String asm = generate(cw -> {
            cw.writeFunction("Main.f", 0);
            cw.writeLabel("LOOP");
            cw.writeGoto("LOOP");
            cw.writeFunction("Main.g", 0);
            cw.writeLabel("LOOP");
        });
        assertTrue(asm.contains("(Main.f$LOOP)"));
        assertTrue(asm.contains(lines("@Main.f$LOOP", "0;JMP")));
        assertTrue(asm.contains("(Main.g$LOOP)"));
    }

    @Test
    void ifGotoSaltaQuandoACondicaoNaoEZero() {
        assertEquals(lines("// if-goto END", "@SP", "AM=M-1", "D=M", "@Foo$END", "D;JNE"),
                generate(cw -> cw.writeIf("END")));
    }

    @Test
    void functionComZeroVariaveisNaoEmpilhaNada() {
        assertEquals(lines("// function Main.f 0", "(Main.f)"),
                generate(cw -> cw.writeFunction("Main.f", 0)));
    }

    @Test
    void functionZeraAsVariaveisLocais() {
        assertEquals(lines("// function Main.f 2", "(Main.f)", "@SP", "A=M",
                        "M=0", "A=A+1", "M=0", "A=A+1", "D=A", "@SP", "M=D"),
                generate(cw -> cw.writeFunction("Main.f", 2)));
    }

    @Test
    void callGeraRotuloDeRetornoUnicoPorChamada() {
        String asm = generate(cw -> {
            cw.writeFunction("Main.main", 0);
            cw.writeCall("Main.f", 2);
            cw.writeCall("Main.f", 2);
        });
        assertTrue(asm.contains("@Main.main$ret.0") && asm.contains("(Main.main$ret.0)"));
        assertTrue(asm.contains("@Main.main$ret.1") && asm.contains("(Main.main$ret.1)"));
        // ARG = SP - 5 - 2
        assertTrue(asm.contains(lines("@SP", "D=M", "@7", "D=D-A", "@ARG", "M=D")));
        assertTrue(asm.contains(lines("@Main.f", "0;JMP", "(Main.main$ret.0)")));
    }

    @Test
    void callEmpilhaOsQuatroPonteirosDoChamador() {
        String asm = generate(cw -> cw.writeCall("Main.f", 0));
        int lcl = asm.indexOf("@LCL\nD=M");
        int arg = asm.indexOf("@ARG\nD=M");
        int self = asm.indexOf("@THIS\nD=M");
        int that = asm.indexOf("@THAT\nD=M");
        assertTrue(lcl >= 0 && lcl < arg && arg < self && self < that);
    }

    @Test
    void returnLeOEnderecoDeRetornoAntesDeGravarOValor() {
        String asm = generate(CodeWriter::writeReturn);
        assertTrue(asm.indexOf("@R14\nM=D") < asm.indexOf("@ARG\nA=M\nM=D"));
        assertTrue(asm.endsWith(lines("@R14", "A=M", "0;JMP")));
    }

    @Test
    void bootstrapInicializaSPEChamaSysInit() {
        String asm = generate(CodeWriter::writeInit);
        assertTrue(asm.startsWith(lines("// bootstrap", "@256", "D=A", "@SP", "M=D")));
        assertTrue(asm.contains("// call Sys.init 0"));
        assertTrue(asm.contains(lines("@Sys.init", "0;JMP", "(Bootstrap$ret.0)")));
        assertFalse(asm.contains("@Foo"));
    }
}
