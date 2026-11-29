package main;

import codewriter.CodeWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Stream;
import parser.Parser;

/** Ponto de entrada: traduz um arquivo .vm ou um diretório com vários .vm para um único .asm. */
public final class Main {

    private Main() { }

    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Uso: vmtranslator <arquivo.vm | diretório>");
            System.exit(2);
        }
        try {
            Path output = translate(Paths.get(args[0]));
            System.out.println("Gerado: " + output);
        } catch (IllegalArgumentException | IOException e) {
            System.err.println("Erro: " + e.getMessage());
            System.exit(1);
        }
    }

    /** Traduz a entrada (arquivo ou diretório) e devolve o caminho do .asm gerado. */
    public static Path translate(Path input) throws IOException {
        List<Path> files;
        Path output;
        boolean bootstrap = false;

        if (Files.isDirectory(input)) {
            files = listVmFiles(input);
            String name = input.toAbsolutePath().normalize().getFileName().toString();
            output = input.resolve(name + ".asm"); // Xxx/Xxx.asm
            // o bootstrap só é gerado quando o diretório contém Sys.vm
            bootstrap = files.stream()
                    .anyMatch(f -> f.getFileName().toString().equals("Sys.vm"));
        } else {
            files = List.of(requireVmFile(input));
            output = withAsmExtension(input); // Xxx.vm -> Xxx.asm
        }

        try (CodeWriter writer = new CodeWriter(output)) {
            if (bootstrap) {
                writer.writeInit();
            }
            for (Path file : files) {
                writer.setFileName(baseName(file)); // prefixo dos static
                translateFile(new Parser(file), writer);
            }
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(output); // não deixa um .asm incompleto
            throw e;
        }
        return output;
    }

    private static void translateFile(Parser parser, CodeWriter writer) {
        while (parser.hasMoreCommands()) {
            parser.advance();
            switch (parser.commandType()) {
                case C_ARITHMETIC -> writer.writeArithmetic(parser.arg1());
                case C_PUSH -> writer.writePush(parser.arg1(), parser.arg2());
                case C_POP -> writer.writePop(parser.arg1(), parser.arg2());
                case C_LABEL -> writer.writeLabel(parser.arg1());
                case C_GOTO -> writer.writeGoto(parser.arg1());
                case C_IF -> writer.writeIf(parser.arg1());
                case C_FUNCTION -> writer.writeFunction(parser.arg1(), parser.arg2());
                case C_CALL -> writer.writeCall(parser.arg1(), parser.arg2());
                case C_RETURN -> writer.writeReturn();
            }
        }
    }

    private static Path requireVmFile(Path input) {
        if (!input.getFileName().toString().endsWith(".vm")) {
            throw new IllegalArgumentException(
                    "a entrada deve ser um arquivo .vm ou um diretório: " + input);
        }
        if (!Files.isRegularFile(input)) {
            throw new IllegalArgumentException("arquivo não encontrado: " + input);
        }
        return input;
    }

    private static Path withAsmExtension(Path vmFile) {
        String name = vmFile.getFileName().toString();
        return vmFile.resolveSibling(name.substring(0, name.length() - 3) + ".asm");
    }

    private static String baseName(Path vmFile) {
        String name = vmFile.getFileName().toString();
        return name.substring(0, name.length() - 3);
    }

    /** Os .vm do diretório (sem descer em subpastas), em ordem alfabética. */
    private static List<Path> listVmFiles(Path directory) throws IOException {
        try (Stream<Path> entries = Files.list(directory)) {
            List<Path> files = entries
                    .filter(p -> Files.isRegularFile(p)
                            && p.getFileName().toString().endsWith(".vm"))
                    .sorted()
                    .toList();
            if (files.isEmpty()) {
                throw new IllegalArgumentException("nenhum arquivo .vm em " + directory);
            }
            return files;
        }
    }
}