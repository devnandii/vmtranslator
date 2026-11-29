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

    @Test
    void diretorioComSysVmGeraBootstrapEUmUnicoAsm(@TempDir Path dir) throws IOException {
        Path prog = Files.createDirectory(dir.resolve("Prog"));
        Files.writeString(prog.resolve("Sys.vm"), "function Sys.init 0\nlabel END\ngoto END\n");
        Files.writeString(prog.resolve("Main.vm"), "function Main.f 0\npush constant 1\nreturn\n");

        Path asm = Main.translate(prog);

        assertEquals(prog.resolve("Prog.asm"), asm);
        String text = Files.readString(asm);
        assertTrue(text.startsWith("// bootstrap\n@256\n"));
        assertTrue(text.contains("(Main.f)") && text.contains("(Sys.init)"));
        assertTrue(text.indexOf("(Main.f)") < text.indexOf("(Sys.init)"),
                "ordem alfabética dos arquivos");
    }

    @Test
    void diretorioSemSysVmNaoGeraBootstrap(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("Foo.vm"), "push constant 1\n");
        String text = Files.readString(Main.translate(dir));
        assertFalse(text.contains("// bootstrap"));
    }

    @Test
    void staticFicaSeparadoPorArquivo(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("Class1.vm"), "push static 0\n");
        Files.writeString(dir.resolve("Class2.vm"), "push static 0\n");

        String text = Files.readString(Main.translate(dir));

        assertTrue(text.contains("@Class1.0") && text.contains("@Class2.0"));
    }

    @Test
    void diretorioSemArquivosVmFalha(@TempDir Path dir) {
        assertThrows(IllegalArgumentException.class, () -> Main.translate(dir));
    }
}