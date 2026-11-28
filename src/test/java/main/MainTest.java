package main;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MainTest {

    @Test
    void traduzUmArquivoParaOMesmoDiretorio(@TempDir Path dir) throws IOException {
        Path vm = dir.resolve("SimpleAdd.vm");
        Files.writeString(vm, "push constant 7\npush constant 8\nadd // soma\n");

        Path asm = Main.translate(vm);

        assertEquals(dir.resolve("SimpleAdd.asm"), asm);
        String text = Files.readString(asm);
        assertTrue(text.contains("// push constant 7"));
        assertTrue(text.contains("// add"));
    }

    @Test
    void rejeitaEntradaSemExtensaoVm(@TempDir Path dir) throws IOException {
        Path txt = Files.writeString(dir.resolve("Foo.txt"), "add\n");
        assertThrows(IllegalArgumentException.class, () -> Main.translate(txt));
    }

    @Test
    void rejeitaArquivoInexistente(@TempDir Path dir) {
        assertThrows(IllegalArgumentException.class, () -> Main.translate(dir.resolve("Nao.vm")));
    }

    @Test
    void erroNaTraducaoNaoDeixaAsmParaTras(@TempDir Path dir) throws IOException {
        Path vm = Files.writeString(dir.resolve("Bad.vm"), "push constant 1\nmul\n");

        assertThrows(IllegalArgumentException.class, () -> Main.translate(vm));

        assertFalse(Files.exists(dir.resolve("Bad.asm")));
    }
}