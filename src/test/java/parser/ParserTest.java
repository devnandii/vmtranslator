package parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ParserTest {

    /** Grava as linhas num arquivo .vm temporário e abre um Parser sobre ele. */
    private static Parser parserOf(Path dir, String... lines) throws IOException {
        Path file = dir.resolve("Teste.vm");
        Files.write(file, List.of(lines));
        return new Parser(file);
    }

    @Test
    void ignoraComentariosEspacosELinhasEmBranco(@TempDir Path dir) throws IOException {
        Parser p = parserOf(dir, "// cabeçalho", "", "   push constant 7   // fim de linha", "\t", "add");

        assertTrue(p.hasMoreCommands());
        p.advance();
        assertEquals(CommandType.C_PUSH, p.commandType());
        assertEquals("constant", p.arg1());
        assertEquals(7, p.arg2());

        p.advance();
        assertEquals(CommandType.C_ARITHMETIC, p.commandType());
        assertEquals("add", p.arg1());
        assertFalse(p.hasMoreCommands());
    }

    @Test
    void classificaPushEPop(@TempDir Path dir) throws IOException {
        Parser p = parserOf(dir, "push local 2", "pop temp 6");
        p.advance();
        assertEquals(CommandType.C_PUSH, p.commandType());
        assertEquals("local", p.arg1());
        assertEquals(2, p.arg2());
        p.advance();
        assertEquals(CommandType.C_POP, p.commandType());
        assertEquals("temp", p.arg1());
        assertEquals(6, p.arg2());
    }

    @Test
    void reconheceTodosOsComandosAritmeticos(@TempDir Path dir) throws IOException {
        String[] all = {"add", "sub", "neg", "eq", "gt", "lt", "and", "or", "not"};
        Parser p = parserOf(dir, all);
        for (String name : all) {
            p.advance();
            assertEquals(CommandType.C_ARITHMETIC, p.commandType());
            assertEquals(name, p.arg1());
        }
    }

    @Test
    void comandoDesconhecidoLancaExcecao(@TempDir Path dir) throws IOException {
        Parser p = parserOf(dir, "mul");
        p.advance();
        assertThrows(IllegalArgumentException.class, p::commandType);
    }

    @Test
    void advanceSemMaisComandosLancaExcecao(@TempDir Path dir) throws IOException {
        Parser p = parserOf(dir, "add");
        p.advance();
        assertThrows(NoSuchElementException.class, p::advance);
    }

    @Test
    void classificaControleDeFluxo(@TempDir Path dir) throws IOException {
        Parser p = parserOf(dir, "label LOOP", "goto LOOP", "if-goto END");
        p.advance();
        assertEquals(CommandType.C_LABEL, p.commandType());
        assertEquals("LOOP", p.arg1());
        p.advance();
        assertEquals(CommandType.C_GOTO, p.commandType());
        p.advance();
        assertEquals(CommandType.C_IF, p.commandType());
        assertEquals("END", p.arg1());
    }

    @Test
    void classificaFunctionCallEReturn(@TempDir Path dir) throws IOException {
        Parser p = parserOf(dir, "function Main.fib 2", "call Main.fib 1", "return");
        p.advance();
        assertEquals(CommandType.C_FUNCTION, p.commandType());
        assertEquals("Main.fib", p.arg1());
        assertEquals(2, p.arg2());
        p.advance();
        assertEquals(CommandType.C_CALL, p.commandType());
        assertEquals(1, p.arg2());
        p.advance();
        assertEquals(CommandType.C_RETURN, p.commandType());
        assertThrows(IllegalStateException.class, p::arg1);
    }
}